from __future__ import annotations

import pandas as pd


def clean_fraud_dataset(df: pd.DataFrame) -> pd.DataFrame:
    """
    Cleans a credit-card-style fraud dataset into a normalized transaction table.

    Expected (flexible) inputs:
    - If present: `Time`, `Amount`, and a label column like `Class` or `is_fraud`.
    - If present: anonymized features like `V1..V28` are preserved.
    """
    out = df.copy()

    # Standardize column names
    out.columns = [c.strip() for c in out.columns]

    # Drop exact duplicates
    out = out.drop_duplicates()

    # Amount cleanup
    amount_col = "Amount" if "Amount" in out.columns else next((c for c in out.columns if c.lower() == "amount"), None)
    if amount_col:
        out[amount_col] = pd.to_numeric(out[amount_col], errors="coerce")
        out = out[out[amount_col].notna()]
        out = out[out[amount_col] >= 0]
        if amount_col != "amount":
            out = out.rename(columns={amount_col: "amount"})
    elif "amount" not in out.columns:
        raise ValueError("Fraud dataset must include an amount column (e.g., Amount).")

    # Time cleanup (optional)
    if "Time" in out.columns and "event_time" not in out.columns:
        # Common Kaggle dataset uses seconds since first transaction.
        out["event_time_seconds"] = pd.to_numeric(out["Time"], errors="coerce")
        out = out.drop(columns=["Time"])

    # Label cleanup (optional)
    label_col = None
    for c in ("Class", "class", "is_fraud", "fraud_label", "label"):
        if c in out.columns:
            label_col = c
            break
    if label_col:
        out[label_col] = pd.to_numeric(out[label_col], errors="coerce")
        out = out[out[label_col].notna()]
        out[label_col] = (out[label_col].astype(int) > 0).astype(int)
        if label_col != "fraud_label":
            out = out.rename(columns={label_col: "fraud_label"})

    # Basic sanity: remove empty columns
    empty_cols = [c for c in out.columns if out[c].isna().all()]
    if empty_cols:
        out = out.drop(columns=empty_cols)

    # Add standard fields used downstream
    out["event_type"] = "card_txn"

    return out.reset_index(drop=True)

