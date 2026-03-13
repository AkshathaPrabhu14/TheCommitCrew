from __future__ import annotations

import re
from dataclasses import dataclass
from difflib import get_close_matches
from pathlib import Path

import pandas as pd


def _norm_text(s: str) -> str:
    s = s or ""
    s = s.strip().lower()
    s = re.sub(r"[\.\,\/\-\(\)]+", " ", s)
    s = re.sub(r"\s+", " ", s).strip()
    return s


@dataclass(frozen=True)
class DistrictMap:
    """
    Expects a reference CSV with columns:
    - state
    - district_raw (optional, for alias rows)
    - district_canonical
    - district_code (optional)
    """

    ref: pd.DataFrame

    @staticmethod
    def from_csv(path: Path) -> "DistrictMap":
        ref = pd.read_csv(path)
        ref.columns = [c.strip() for c in ref.columns]
        required = {"state", "district_canonical"}
        missing = required - set(ref.columns)
        if missing:
            raise ValueError(f"district mapping missing columns: {sorted(missing)}")
        if "district_raw" not in ref.columns:
            ref["district_raw"] = ref["district_canonical"]
        ref["state_norm"] = ref["state"].astype(str).map(_norm_text)
        ref["district_raw_norm"] = ref["district_raw"].astype(str).map(_norm_text)
        ref["district_canonical_norm"] = ref["district_canonical"].astype(str).map(_norm_text)
        return DistrictMap(ref=ref)

    def map(self, state: str | None, district: str | None) -> dict:
        state_n = _norm_text(state or "")
        dist_n = _norm_text(district or "")
        if not state_n or not dist_n:
            return {"district_canonical": None, "district_code": None, "district_match_type": "missing"}

        candidates = self.ref[self.ref["state_norm"] == state_n]
        if candidates.empty:
            return {"district_canonical": None, "district_code": None, "district_match_type": "state_not_found"}

        # Exact match on alias
        exact = candidates[candidates["district_raw_norm"] == dist_n]
        if not exact.empty:
            row = exact.iloc[0]
            return {
                "district_canonical": row["district_canonical"],
                "district_code": row["district_code"] if "district_code" in row.index else None,
                "district_match_type": "exact",
            }

        # Fuzzy match
        pool = candidates["district_raw_norm"].dropna().unique().tolist()
        close = get_close_matches(dist_n, pool, n=1, cutoff=0.86)
        if close:
            row = candidates[candidates["district_raw_norm"] == close[0]].iloc[0]
            return {
                "district_canonical": row["district_canonical"],
                "district_code": row["district_code"] if "district_code" in row.index else None,
                "district_match_type": "fuzzy",
            }

        return {"district_canonical": None, "district_code": None, "district_match_type": "no_match"}


def map_districts(
    gov_df: pd.DataFrame,
    mapping: DistrictMap,
    state_col: str = "state",
    district_col: str = "district",
) -> pd.DataFrame:
    out = gov_df.copy()
    out.columns = [c.strip() for c in out.columns]

    def _apply(row: pd.Series) -> pd.Series:
        res = mapping.map(row.get(state_col), row.get(district_col))
        return pd.Series(res)

    mapped = out.apply(_apply, axis=1)
    out["district_canonical"] = mapped["district_canonical"]
    out["district_code"] = mapped["district_code"]
    out["district_match_type"] = mapped["district_match_type"]
    return out

