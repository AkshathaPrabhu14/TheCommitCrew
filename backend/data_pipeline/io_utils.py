from __future__ import annotations

from dataclasses import dataclass
from pathlib import Path
from typing import Literal

import pandas as pd


FileFormat = Literal["csv", "parquet"]


@dataclass(frozen=True)
class Paths:
    raw_dir: Path
    ref_dir: Path
    out_dir: Path

    @staticmethod
    def default(project_root: Path) -> "Paths":
        return Paths(
            raw_dir=project_root / "data" / "raw",
            ref_dir=project_root / "data" / "reference",
            out_dir=project_root / "artifacts" / "processed",
        )


def ensure_dirs(*dirs: Path) -> None:
    for d in dirs:
        d.mkdir(parents=True, exist_ok=True)


def read_table(path: Path) -> pd.DataFrame:
    if not path.exists():
        raise FileNotFoundError(f"Missing input: {path}")
    suffix = path.suffix.lower()
    if suffix == ".csv":
        return pd.read_csv(path)
    if suffix in (".parquet", ".pq"):
        return pd.read_parquet(path)
    raise ValueError(f"Unsupported format: {path} (expected .csv or .parquet)")


def write_parquet(df: pd.DataFrame, path: Path) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    df.to_parquet(path, index=False)

