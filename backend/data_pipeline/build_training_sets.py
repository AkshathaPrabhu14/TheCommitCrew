from __future__ import annotations

from dataclasses import dataclass
from pathlib import Path

import numpy as np
import pandas as pd

from .district_mapping import DistrictMap, map_districts
from .fraud_cleaning import clean_fraud_dataset
from .household_normalization import normalize_income_and_demographics
from .io_utils import Paths, ensure_dirs, read_table, write_parquet
from .synthetic_features import add_agent_risk_score, add_past_fraud_history


@dataclass(frozen=True)
class PipelineInputs:
    fraud_path: Path
    household_path: Path
    gov_expenditure_path: Path
    district_map_path: Path


def _coerce_household_ids(df: pd.DataFrame) -> pd.DataFrame:
    out = df.copy()
    out.columns = [c.strip() for c in out.columns]
    # Make sure we have stable join keys.
    for col in ("person_id", "household_id"):
        if col in out.columns:
            out[col] = out[col].astype(str)
    return out


def _prepare_household(df: pd.DataFrame) -> pd.DataFrame:
    out = _coerce_household_ids(df)
    out = normalize_income_and_demographics(out)
    return out


def _prepare_gov_expenditure(df: pd.DataFrame, district_map: DistrictMap) -> pd.DataFrame:
    out = df.copy()
    out.columns = [c.strip() for c in out.columns]

    # Map districts -> canonical names/codes
    if "state" in out.columns and "district" in out.columns:
        out = map_districts(out, district_map, state_col="state", district_col="district")

    # Standardize key columns for downstream aggregations
    if "amount" not in out.columns:
        # Accept common column names
        for c in ("expenditure", "spent_amount", "value", "Amount"):
            if c in out.columns:
                out = out.rename(columns={c: "amount"})
                break
    out["amount"] = pd.to_numeric(out.get("amount"), errors="coerce")
    out = out[out["amount"].notna()]
    out = out[out["amount"] >= 0]

    # Time
    for c in ("event_time", "date", "transaction_date", "month"):
        if c in out.columns:
            out["event_time"] = pd.to_datetime(out[c], errors="coerce")
            break
    if "event_time" not in out.columns:
        out["event_time"] = pd.NaT

    out["event_type"] = "gov_expenditure"
    return out.reset_index(drop=True)


def _fraud_to_events(fraud_df: pd.DataFrame) -> pd.DataFrame:
    out = fraud_df.copy()

    # Construct minimal unified event schema columns
    if "event_time" not in out.columns:
        out["event_time"] = pd.NaT
        if "event_time_seconds" in out.columns:
            out["event_time"] = pd.to_datetime(out["event_time_seconds"], unit="s", origin="unix", errors="coerce")

    # Some datasets use "Amount" already normalized in clean step
    if "amount" not in out.columns:
        raise ValueError("clean_fraud_dataset must produce `amount`.")

    # Fill optional columns
    out["scheme_id"] = None
    out["person_id"] = None
    out["household_id"] = None
    out["state"] = None
    out["district_canonical"] = None
    out["district_code"] = None
    out["txn_channel"] = "card"

    return out.reset_index(drop=True)


def build_all(paths: Paths, inputs: PipelineInputs) -> dict[str, Path]:
    ensure_dirs(paths.out_dir)

    # Load reference mapping
    district_map = DistrictMap.from_csv(inputs.district_map_path)

    # Load raw datasets
    fraud_raw = read_table(inputs.fraud_path)
    household_raw = read_table(inputs.household_path)
    gov_raw = read_table(inputs.gov_expenditure_path)

    # Clean/normalize each dataset
    fraud_clean = clean_fraud_dataset(fraud_raw)
    household_clean = _prepare_household(household_raw)
    gov_clean = _prepare_gov_expenditure(gov_raw, district_map)

    # Add synthetic features on the tables that can support them
    # Applications table may not exist yet; for now we support agent_risk_score on household if agent_id exists.
    household_feat = add_agent_risk_score(household_clean)

    # For cross-cutting "past fraud history", we apply on event-like tables where fraud_label exists.
    fraud_events = add_past_fraud_history(_fraud_to_events(fraud_clean), entity_id_col="person_id", label_col="fraud_label")

    # Build a combined events table (fund_flow_event-like) for model building
    common_cols = sorted(set(fraud_events.columns).union(set(gov_clean.columns)))
    combined_events = pd.concat(
        [fraud_events.reindex(columns=common_cols), gov_clean.reindex(columns=common_cols)],
        ignore_index=True,
    )

    # Write processed tables
    out_paths: dict[str, Path] = {}
    out_paths["fraud_clean"] = paths.out_dir / "fraud_clean.parquet"
    out_paths["household_profile"] = paths.out_dir / "person_household_profile.parquet"
    out_paths["gov_expenditure_clean"] = paths.out_dir / "gov_expenditure_clean.parquet"
    out_paths["combined_events"] = paths.out_dir / "combined_events.parquet"

    write_parquet(fraud_clean, out_paths["fraud_clean"])
    write_parquet(household_feat, out_paths["household_profile"])
    write_parquet(gov_clean, out_paths["gov_expenditure_clean"])
    write_parquet(combined_events, out_paths["combined_events"])

    # Training tables (minimal defaults; you can enrich once portal/payment data exists)
    # 1) Fraud model training table: card_txn events with label if present
    train_fraud = combined_events[combined_events["event_type"] == "card_txn"].copy()
    if "fraud_label" not in train_fraud.columns:
        train_fraud["fraud_label"] = np.nan
    out_paths["train_fraud"] = paths.out_dir / "train_fraud.parquet"
    write_parquet(train_fraud, out_paths["train_fraud"])

    # 2) Eligibility model: household + (future) application_claim join.
    # For now: emit normalized household profile as eligibility training base.
    out_paths["train_eligibility_base"] = paths.out_dir / "train_eligibility_base.parquet"
    write_parquet(household_feat, out_paths["train_eligibility_base"])

    # 3) Leakage model: aggregate gov expenditure by scheme/district/month if possible.
    gov = gov_clean.copy()
    if "scheme_id" not in gov.columns:
        gov["scheme_id"] = None
    gov["month"] = pd.to_datetime(gov["event_time"], errors="coerce").dt.to_period("M").astype(str)
    leakage_agg = (
        gov.groupby(["scheme_id", "district_canonical", "month"], dropna=False)
        .agg(total_expenditure=("amount", "sum"), tx_count=("amount", "size"))
        .reset_index()
    )
    out_paths["train_leakage"] = paths.out_dir / "train_leakage.parquet"
    write_parquet(leakage_agg, out_paths["train_leakage"])

    return out_paths

