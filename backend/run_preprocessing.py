from __future__ import annotations

import argparse
from pathlib import Path

from data_pipeline.build_training_sets import PipelineInputs, build_all
from data_pipeline.io_utils import Paths


def main() -> int:
    parser = argparse.ArgumentParser(description="Governance platform preprocessing pipeline")
    parser.add_argument("--fraud", required=True, help="Path to credit card fraud dataset (csv/parquet)")
    parser.add_argument("--household", required=True, help="Path to Indian household dataset (csv/parquet)")
    parser.add_argument("--gov", required=True, help="Path to government welfare expenditure dataset (csv/parquet)")
    parser.add_argument(
        "--district-map",
        required=True,
        help="Path to district mapping CSV (state,district_raw,district_canonical,district_code)",
    )
    parser.add_argument(
        "--project-root",
        default=str(Path(__file__).resolve().parents[1]),
        help="Project root folder (defaults to repo root)",
    )
    args = parser.parse_args()

    project_root = Path(args.project_root).resolve()
    paths = Paths.default(project_root)
    inputs = PipelineInputs(
        fraud_path=Path(args.fraud).resolve(),
        household_path=Path(args.household).resolve(),
        gov_expenditure_path=Path(args.gov).resolve(),
        district_map_path=Path(args.district_map).resolve(),
    )

    out = build_all(paths, inputs)
    print("Wrote artifacts:")
    for k, v in out.items():
        print(f"- {k}: {v}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())

