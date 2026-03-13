from __future__ import annotations

import numpy as np
import pandas as pd


def add_agent_risk_score(applications: pd.DataFrame) -> pd.DataFrame:
    """
    Creates an `agent_risk_score` using historical confirmed fraud rate for each agent_id.

    Inputs:
    - applications: application_claim-like table with columns:
      - agent_id (optional)
      - fraud_label (optional; 1 if confirmed fraudulent application/claim)
      - application_date or event_time (optional, used for leakage-avoidance if you later add time-splitting)
    """
    out = applications.copy()
    if "agent_id" not in out.columns:
        out["agent_risk_score"] = 0.0
        out["agent_app_count"] = 0
        return out

    # If fraud_label is unavailable, treat risk as volume-based proxy.
    if "fraud_label" not in out.columns:
        grp = out.groupby("agent_id", dropna=False).size().rename("agent_app_count").reset_index()
        out = out.merge(grp, on="agent_id", how="left")
        out["agent_risk_score"] = np.log1p(out["agent_app_count"].fillna(0)).astype(float)
        return out

    tmp = out[["agent_id", "fraud_label"]].copy()
    tmp["fraud_label"] = pd.to_numeric(tmp["fraud_label"], errors="coerce").fillna(0).astype(int)

    agg = (
        tmp.groupby("agent_id", dropna=False)
        .agg(agent_app_count=("fraud_label", "size"), agent_fraud_rate=("fraud_label", "mean"))
        .reset_index()
    )
    # Smooth small counts toward global mean
    global_mean = tmp["fraud_label"].mean() if len(tmp) else 0.0
    k = 20.0
    agg["agent_risk_score"] = (agg["agent_fraud_rate"] * agg["agent_app_count"] + global_mean * k) / (
        agg["agent_app_count"] + k
    )

    out = out.merge(agg[["agent_id", "agent_app_count", "agent_risk_score"]], on="agent_id", how="left")
    out["agent_risk_score"] = out["agent_risk_score"].fillna(global_mean).astype(float)
    out["agent_app_count"] = out["agent_app_count"].fillna(0).astype(int)
    return out


def add_past_fraud_history(
    df: pd.DataFrame,
    entity_id_col: str = "person_id",
    label_col: str = "fraud_label",
    time_col: str | None = None,
) -> pd.DataFrame:
    """
    Adds `past_fraud_count` and `past_fraud_rate` per entity.

    If `time_col` is provided, this function *does not* yet do strict "past-only" leakage prevention.
    It produces global history across the dataset; for proper training, compute these within a
    time-aware split (train -> fit aggregates; apply to val/test).
    """
    out = df.copy()
    if entity_id_col not in out.columns or label_col not in out.columns:
        out["past_fraud_count"] = 0
        out["past_fraud_rate"] = 0.0
        return out

    tmp = out[[entity_id_col, label_col]].copy()
    tmp[label_col] = pd.to_numeric(tmp[label_col], errors="coerce").fillna(0).astype(int)

    agg = (
        tmp.groupby(entity_id_col, dropna=False)
        .agg(past_fraud_count=(label_col, "sum"), total_events=(label_col, "size"))
        .reset_index()
    )
    agg["past_fraud_rate"] = agg["past_fraud_count"] / agg["total_events"].clip(lower=1)

    out = out.merge(agg[[entity_id_col, "past_fraud_count", "past_fraud_rate"]], on=entity_id_col, how="left")
    out["past_fraud_count"] = out["past_fraud_count"].fillna(0).astype(int)
    out["past_fraud_rate"] = out["past_fraud_rate"].fillna(0.0).astype(float)

    if time_col and time_col in out.columns:
        out[time_col] = pd.to_datetime(out[time_col], errors="coerce")

    return out

