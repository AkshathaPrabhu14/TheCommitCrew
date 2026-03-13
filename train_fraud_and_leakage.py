import argparse
import json
import os
import re
from dataclasses import dataclass
from typing import Dict, List, Tuple

import joblib
import numpy as np
import pandas as pd
from sklearn.compose import ColumnTransformer
from sklearn.ensemble import RandomForestRegressor
from sklearn.linear_model import LogisticRegression
from sklearn.metrics import (
    classification_report,
    roc_auc_score,
    mean_absolute_error,
    r2_score,
)
from sklearn.model_selection import train_test_split
from sklearn.pipeline import Pipeline
from sklearn.preprocessing import StandardScaler


@dataclass(frozen=True)
class TrainedArtifact:
    task: str
    model_path: str
    metrics_path: str
    n_rows: int
    extra: Dict[str, str]


def _train_creditcard_fraud(
    path: str, out_dir: str, seed: int = 42
) -> TrainedArtifact:
    df = pd.read_csv(path)
    if "Class" not in df.columns:
        raise ValueError("Expected 'Class' column in creditcard.csv")

    X = df.drop(columns=["Class"])
    y = df["Class"].astype(int)

    X_train, X_test, y_train, y_test = train_test_split(
        X,
        y,
        test_size=0.2,
        random_state=seed,
        stratify=y,
    )

    model = Pipeline(
        steps=[
            ("scaler", StandardScaler()),
            (
                "clf",
                LogisticRegression(
                    class_weight="balanced",
                    max_iter=1000,
                    n_jobs=-1,
                ),
            ),
        ]
    )

    model.fit(X_train, y_train)

    y_prob = model.predict_proba(X_test)[:, 1]
    y_pred = (y_prob >= 0.5).astype(int)

    report = classification_report(
        y_test, y_pred, output_dict=True, zero_division=0
    )
    try:
        auc = roc_auc_score(y_test, y_prob)
    except Exception:
        auc = float("nan")

    report["roc_auc"] = auc

    model_path = os.path.join(out_dir, "fraud_creditcard_logreg.joblib")
    metrics_path = os.path.join(out_dir, "fraud_creditcard_metrics.json")
    joblib.dump(model, model_path)
    with open(metrics_path, "w", encoding="utf-8") as f:
        json.dump(report, f, indent=2)

    return TrainedArtifact(
        task="fraud_detection:creditcard",
        model_path=model_path,
        metrics_path=metrics_path,
        n_rows=int(df.shape[0]),
        extra={
            "positive_rate": f"{float((y == 1).mean()):.6f}",
        },
    )


def _parse_percentage(s: str) -> float:
    if pd.isna(s):
        return np.nan
    s = str(s).strip()
    if s.endswith("%"):
        s = s[:-1]
    s = s.replace(",", "")
    try:
        return float(s)
    except ValueError:
        return np.nan


def _train_leakage_risk(
    path: str, out_dir: str, seed: int = 42
) -> TrainedArtifact:
    df = pd.read_csv(path)
    if "Risk_Score (Target)" not in df.columns:
        raise ValueError(
            "Expected 'Risk_Score (Target)' column in leakage CSV"
        )

    target_col = "Risk_Score (Target)"
    y = pd.to_numeric(df[target_col], errors="coerce")

    # Prepare features (convert % strings and numbers)
    feature_cols: List[str] = []
    for col in df.columns:
        if col == target_col or col.lower() == "district":
            continue
        feature_cols.append(col)

    X = df[feature_cols].copy()

    # Convert percentage-like columns
    for col in feature_cols:
        if X[col].dtype == object:
            if X[col].astype(str).str.endswith("%").any():
                X[col] = X[col].map(_parse_percentage)
            else:
                # Attempt generic numeric conversion
                X[col] = (
                    X[col]
                    .astype(str)
                    .str.replace(",", "", regex=False)
                    .replace("", np.nan)
                )
                X[col] = pd.to_numeric(X[col], errors="coerce")

    mask = y.notna()
    X = X[mask]
    y = y[mask]

    X_train, X_test, y_train, y_test = train_test_split(
        X,
        y,
        test_size=0.3,
        random_state=seed,
    )

    numeric_features = list(X.columns)
    preprocessor = ColumnTransformer(
        transformers=[
            ("num", StandardScaler(), numeric_features),
        ]
    )

    model = Pipeline(
        steps=[
            ("pre", preprocessor),
            (
                "reg",
                RandomForestRegressor(
                    n_estimators=300,
                    random_state=seed,
                    n_jobs=-1,
                ),
            ),
        ]
    )

    model.fit(X_train, y_train)
    y_pred = model.predict(X_test)

    metrics = {
        "r2": r2_score(y_test, y_pred),
        "mae": mean_absolute_error(y_test, y_pred),
    }

    model_path = os.path.join(out_dir, "leakage_district_rf.joblib")
    metrics_path = os.path.join(out_dir, "leakage_district_metrics.json")
    joblib.dump(model, model_path)
    with open(metrics_path, "w", encoding="utf-8") as f:
        json.dump(metrics, f, indent=2)

    return TrainedArtifact(
        task="leakage_risk:district",
        model_path=model_path,
        metrics_path=metrics_path,
        n_rows=int(df.shape[0]),
        extra={"feature_cols": ",".join(feature_cols)},
    )


def main() -> None:
    parser = argparse.ArgumentParser(
        description=(
            "Train (1) transaction-level fraud model from creditcard.csv "
            "and (2) district-level leakage risk model from ML leakage CSV."
        )
    )
    parser.add_argument(
        "--creditcard",
        default=os.path.join(
            os.path.dirname(__file__), "creditcard.csv"
        ),
        help="Path to creditcard.csv (Kaggle-style fraud dataset).",
    )
    parser.add_argument(
        "--leakage",
        default=(
            r"C:\Users\navya\Downloads\ML Data for District Leakage Prediction - ML Data for District Leakage Prediction.csv"
        ),
        help="Path to district leakage risk CSV.",
    )
    parser.add_argument(
        "--out",
        default=os.path.join(os.path.dirname(__file__), "models"),
        help="Output directory for trained models.",
    )
    parser.add_argument("--seed", type=int, default=42)
    args = parser.parse_args()

    os.makedirs(args.out, exist_ok=True)

    artifacts: List[TrainedArtifact] = []

    # Fraud model
    if os.path.exists(args.creditcard):
        artifacts.append(
            _train_creditcard_fraud(args.creditcard, args.out, args.seed)
        )
    else:
        print(f"[WARN] creditcard file not found: {args.creditcard}")

    # Leakage model
    if os.path.exists(args.leakage):
        artifacts.append(
            _train_leakage_risk(args.leakage, args.out, args.seed)
        )
    else:
        print(f"[WARN] leakage file not found: {args.leakage}")

    print("Trained artifacts:")
    for art in artifacts:
        print(f"- {art.task}")
        print(f"  model:   {art.model_path}")
        print(f"  metrics: {art.metrics_path}")
        print(f"  rows:    {art.n_rows}")
        for k, v in art.extra.items():
            print(f"  {k}: {v}")


if __name__ == "__main__":
    main()

