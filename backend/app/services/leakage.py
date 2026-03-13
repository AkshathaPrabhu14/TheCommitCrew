from __future__ import annotations

from functools import lru_cache
from pathlib import Path
from typing import Any

import joblib
import numpy as np
import pandas as pd


PROJECT_ROOT = Path(__file__).resolve().parents[3]

# Prefer the new model trained into models/, fall back to older artifacts/ path if present.
LEAKAGE_MODEL_PRIMARY = PROJECT_ROOT / "models" / "leakage_district_rf.joblib"
LEAKAGE_MODEL_FALLBACK = PROJECT_ROOT / "artifacts" / "district_leakage_model.joblib"
LEAKAGE_MODEL_PATH = LEAKAGE_MODEL_PRIMARY if LEAKAGE_MODEL_PRIMARY.exists() else LEAKAGE_MODEL_FALLBACK

# Primary CSV path inside the project; if missing, fall back to the user's Downloads copy.
LEAKAGE_CSV_PROJECT = PROJECT_ROOT / "ML Data for District Leakage Prediction - ML Data for District Leakage Prediction.csv"
LEAKAGE_CSV_DOWNLOADS = Path(
    r"C:\Users\navya\Downloads\ML Data for District Leakage Prediction - ML Data for District Leakage Prediction.csv"
)
LEAKAGE_CSV = LEAKAGE_CSV_PROJECT if LEAKAGE_CSV_PROJECT.exists() else LEAKAGE_CSV_DOWNLOADS


NUM_COLS = [
    "Total Population",
    "Rural Population (%)",
    "Literacy Rate (%)",
    "SC/ST Pop (%)",
    "Urbanization (%)",
]


def _parse_numeric(value: Any) -> float:
    if isinstance(value, (int, float)):
        return float(value)
    s = str(value).strip()
    if not s:
        return np.nan
    s = s.replace(",", "").replace("%", "")
    try:
        return float(s)
    except ValueError:
        return np.nan


@lru_cache(maxsize=1)
def load_leakage_model():
    if not LEAKAGE_MODEL_PATH.exists():
        return None, None
    model = joblib.load(LEAKAGE_MODEL_PATH)
    if not LEAKAGE_CSV.exists():
        return model, None
    df = pd.read_csv(LEAKAGE_CSV)
    for col in NUM_COLS:
        if col in df.columns:
            df[col] = df[col].map(_parse_numeric)
    X = df[NUM_COLS].fillna(df[NUM_COLS].median())
    districts = df["District"].tolist() if "District" in df.columns else [f"D{i}" for i in range(len(df))]
    preds = model.predict(X)
    # Clip into [0,1] so we can treat it as probability-like risk.
    preds = np.clip(preds, 0.0, 1.0)
    return model, list(zip(districts, preds, df.get("Risk_Score (Target)", preds)))


def get_district_risks() -> list[dict[str, float | str]]:
    """
    Returns a list of districts with ML-predicted leakage risk.

    If the trained model is available only for a subset (e.g. Karnataka),
    we still return all India states/districts using geo reference data,
    filling unknowns with a neutral prior (0.4).
    """
    _, data = load_leakage_model()
    # Map of district name -> (pred, true_val) for trained subset
    pred_map: dict[str, tuple[float, float | None]] = {}
    if data is not None:
        for district, pred, true_val in data:
            pred_map[str(district)] = (
                float(pred),
                float(true_val) if not pd.isna(true_val) else None,
            )

    # Bring in full state/district mapping
    try:
        from .geo import get_states_and_districts
    except Exception:
        get_states_and_districts = None  # type: ignore[assignment]

    results: list[dict[str, float | str]] = []
    if get_states_and_districts is None:
        # Fallback to only trained districts
        for district, (pred, true_val) in pred_map.items():
            results.append(
                {
                    "district": district,
                    "predicted_risk": pred,
                    "true_risk": true_val,
                }
            )
        return results

    all_geo = get_states_and_districts()
    for state, dists in all_geo.items():
        for district in dists:
            key = str(district)
            if key in pred_map:
                pred, true_val = pred_map[key]
            else:
                pred, true_val = 0.4, None
            results.append(
                {
                    "state": state,
                    "district": key,
                    "predicted_risk": float(pred),
                    "true_risk": true_val,
                }
            )

    return results

