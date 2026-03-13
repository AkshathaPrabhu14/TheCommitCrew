from __future__ import annotations

from functools import lru_cache
from pathlib import Path
from typing import Any

import joblib
import numpy as np
import pandas as pd


PROJECT_ROOT = Path(__file__).resolve().parents[3]

# Prefer new RF model in models/, fall back to old artifacts/ model.
MODEL_PRIMARY = PROJECT_ROOT / "models" / "leakage_district_rf.joblib"
MODEL_FALLBACK = PROJECT_ROOT / "artifacts" / "district_leakage_model.joblib"
MODEL_PATH = MODEL_PRIMARY if MODEL_PRIMARY.exists() else MODEL_FALLBACK

# Prefer CSV in project root, else use the Downloads copy used for training.
DATA_CSV_PROJECT = PROJECT_ROOT / "ML Data for District Leakage Prediction - ML Data for District Leakage Prediction.csv"
DATA_CSV_DOWNLOADS = Path(
    r"C:\Users\navya\Downloads\ML Data for District Leakage Prediction - ML Data for District Leakage Prediction.csv"
)
DATA_CSV = DATA_CSV_PROJECT if DATA_CSV_PROJECT.exists() else DATA_CSV_DOWNLOADS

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
def _load_predictions() -> dict[str, float]:
    if not MODEL_PATH.exists() or not DATA_CSV.exists():
        return {}
    model = joblib.load(MODEL_PATH)
    df = pd.read_csv(DATA_CSV)
    for col in NUM_COLS:
        df[col] = df[col].map(_parse_numeric)
    X = df[NUM_COLS].fillna(df[NUM_COLS].median())
    preds = model.predict(X)
    preds = np.clip(preds, 0.0, 1.0)
    return {str(d): float(p) for d, p in zip(df["District"].astype(str).tolist(), preds)}


def get_district_risk_score(district: str) -> float | None:
    preds = _load_predictions()
    if not preds:
        return None
    # Best-effort match
    if district in preds:
        return preds[district]
    # Case-insensitive lookup
    d_lower = district.strip().lower()
    for k, v in preds.items():
        if k.strip().lower() == d_lower:
            return v
    return None

