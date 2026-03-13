from __future__ import annotations

from typing import Iterable

import numpy as np
import pandas as pd


def _zscore_series(s: pd.Series) -> pd.Series:
    s = pd.to_numeric(s, errors="coerce")
    mu = s.mean(skipna=True)
    sigma = s.std(skipna=True)
    if sigma == 0 or np.isnan(sigma):
        return s * 0
    return (s - mu) / sigma


def normalize_income_and_demographics(
    df: pd.DataFrame,
    income_cols: Iterable[str] = ("monthly_income_total", "declared_income"),
    age_col: str = "age",
) -> pd.DataFrame:
    """
    Normalizes numeric socio-economic fields for ML.

    Output columns (added if source exists):
    - log1p_<col>, z_<col> for each income column
    - age_bucket, z_age
    """
    out = df.copy()

    for col in income_cols:
        if col in out.columns:
            x = pd.to_numeric(out[col], errors="coerce")
            out[f"log1p_{col}"] = np.log1p(x.clip(lower=0))
            out[f"z_{col}"] = _zscore_series(x)

    if age_col in out.columns:
        age = pd.to_numeric(out[age_col], errors="coerce")
        out["z_age"] = _zscore_series(age)
        out["age_bucket"] = pd.cut(
            age,
            bins=[0, 17, 25, 35, 45, 60, 120],
            labels=["0-17", "18-25", "26-35", "36-45", "46-60", "60+"],
            include_lowest=True,
        )

    return out

