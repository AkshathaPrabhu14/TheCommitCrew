from __future__ import annotations

from functools import lru_cache
from pathlib import Path

import numpy as np
import pandas as pd

from .leakage import get_district_risks
from .alerts import _recent_apps


PROJECT_ROOT = Path(__file__).resolve().parents[3]
PAYSIM_PATH = PROJECT_ROOT / "PS_20174392719_1491204439457_log.csv"


def _paysim_column_name(df_cols: list[str], wanted: str) -> str | None:
    lower = {c.lower(): c for c in df_cols}
    return lower.get(wanted.lower())


@lru_cache(maxsize=1)
def compute_fund_aggregates() -> dict:
    """
    Compute demo 'funds released' KPIs from PaySim if present:
    - total_funds_released: sum(amount) over all transactions
    - total_funds_to_beneficiaries: sum(amount) where isFraud==0

    Uses chunked reading to handle large CSVs.
    """
    if not PAYSIM_PATH.exists():
        return {
            "total_funds_released": 0.0,
            "total_funds_to_beneficiaries": 0.0,
            "on_chain_transactions": 0,
            "off_chain_transactions": 0,
            "blockchain_verified_share": 0.0,
        }

    total_amount = 0.0
    total_nonfraud_amount = 0.0
    total_rows = 0
    fraud_rows = 0

    # Read header to discover exact column names
    header = pd.read_csv(PAYSIM_PATH, nrows=0)
    cols = header.columns.tolist()
    amount_col = _paysim_column_name(cols, "amount") or "amount"
    fraud_col = _paysim_column_name(cols, "isFraud") or _paysim_column_name(cols, "is_fraud") or "isFraud"

    usecols = [c for c in (amount_col, fraud_col) if c in cols]
    if len(usecols) != 2:
        # Fallback: can’t compute safely
        return {
            "total_funds_released": 0.0,
            "total_funds_to_beneficiaries": 0.0,
            "on_chain_transactions": 0,
            "off_chain_transactions": 0,
            "blockchain_verified_share": 0.0,
        }

    for chunk in pd.read_csv(PAYSIM_PATH, usecols=usecols, chunksize=250_000):
        amt = pd.to_numeric(chunk[amount_col], errors="coerce").fillna(0.0)
        is_fraud = pd.to_numeric(chunk[fraud_col], errors="coerce").fillna(0).astype(int)
        total_amount += float(amt.sum())
        total_nonfraud_amount += float(amt[is_fraud == 0].sum())
        total_rows += int(len(chunk))
        fraud_rows += int((is_fraud == 1).sum())

    # For hackathon demo: treat a portion as “on-chain verified”
    # (Real implementation would come from blockchain indexer.)
    blockchain_verified_share = 0.6
    on_chain = int(total_rows * blockchain_verified_share)
    off_chain = total_rows - on_chain

    return {
        "total_funds_released": float(np.round(total_amount, 2)),
        "total_funds_to_beneficiaries": float(np.round(total_nonfraud_amount, 2)),
        "on_chain_transactions": on_chain,
        "off_chain_transactions": off_chain,
        "blockchain_verified_share": blockchain_verified_share,
        "fraud_tx_count": fraud_rows,
        "total_tx_count": total_rows,
    }


def compute_beneficiaries_approved() -> int:
    """
    Count approved beneficiaries based on recent application events.

    This is a rolling, in-memory metric suitable for the hackathon demo.
    """
    count = 0
    for e in list(_recent_apps):
        status = str(e.get("eligibility_status") or "").strip().lower()
        if status == "eligible":
            count += 1
    return count

def compute_risk_counts() -> dict:
    districts = get_district_risks()
    if not districts:
        return {"high_risk_districts": 0, "medium_risk_districts": 0, "low_risk_districts": 0}

    high = 0
    med = 0
    low = 0
    for d in districts:
        r = float(d["predicted_risk"])
        if r >= 0.7:
            high += 1
        elif r >= 0.3:
            med += 1
        else:
            low += 1
    return {"high_risk_districts": high, "medium_risk_districts": med, "low_risk_districts": low}

