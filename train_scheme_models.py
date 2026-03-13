import argparse
import json
import os
from dataclasses import dataclass

import joblib
import pandas as pd
from sklearn.feature_extraction.text import TfidfVectorizer
from sklearn.metrics import classification_report
from sklearn.model_selection import train_test_split
from sklearn.pipeline import Pipeline
from sklearn.svm import LinearSVC


@dataclass(frozen=True)
class TrainResult:
    task: str
    model_path: str
    metrics_path: str
    label_col: str
    n_rows: int


def _coalesce_text(df: pd.DataFrame) -> pd.Series:
    parts = []
    for col in ["scheme_name", "details", "benefits", "eligibility", "documents", "tags", "application"]:
        if col in df.columns:
            parts.append(df[col].fillna("").astype(str))
    if not parts:
        raise ValueError("No expected text columns found in dataset.")
    return parts[0].str.cat(parts[1:], sep="\n", na_rep="")


def _clean_columns(df: pd.DataFrame) -> pd.DataFrame:
    df = df.copy()
    df.columns = [("" if c is None else str(c)).strip() for c in df.columns]
    drop_cols = [c for c in df.columns if c == "" or c.lower().startswith("unnamed")]
    if drop_cols:
        df = df.drop(columns=drop_cols, errors="ignore")
    return df


def _train_text_classifier(df: pd.DataFrame, label_col: str, seed: int) -> tuple[Pipeline, dict]:
    df = df[[c for c in df.columns if c in set(df.columns)]].copy()
    if label_col not in df.columns:
        raise ValueError(f"Label column '{label_col}' not found. Available: {list(df.columns)}")

    y = df[label_col].fillna("").astype(str).str.strip()
    X_text = _coalesce_text(df)

    mask = y.ne("") & X_text.ne("")
    X_text = X_text[mask]
    y = y[mask]

    counts = y.value_counts()
    can_stratify = y.nunique() > 1 and (counts.min() >= 2)
    stratify = y if can_stratify else None

    X_train, X_test, y_train, y_test = train_test_split(
        X_text, y, test_size=0.2, random_state=seed, stratify=stratify
    )

    model = Pipeline(
        steps=[
            ("tfidf", TfidfVectorizer(ngram_range=(1, 2), min_df=2, max_df=0.95)),
            ("clf", LinearSVC()),
        ]
    )
    model.fit(X_train, y_train)
    y_pred = model.predict(X_test)
    report = classification_report(y_test, y_pred, output_dict=True, zero_division=0)
    return model, report


def _train_search_index(df: pd.DataFrame) -> tuple[TfidfVectorizer, "scipy.sparse.csr_matrix", pd.DataFrame]:
    df = df.copy()
    text = _coalesce_text(df)
    vectorizer = TfidfVectorizer(ngram_range=(1, 2), min_df=2, max_df=0.95)
    matrix = vectorizer.fit_transform(text)
    return vectorizer, matrix, df


def main() -> None:
    parser = argparse.ArgumentParser(description="Train scheme NLP models from updated_data.csv")
    parser.add_argument(
        "--data",
        default=os.path.join(os.path.dirname(__file__), "updated_data.csv"),
        help="Path to updated_data.csv",
    )
    parser.add_argument(
        "--out",
        default=os.path.join(os.path.dirname(__file__), "models"),
        help="Output directory for trained artifacts",
    )
    parser.add_argument("--seed", type=int, default=42)
    args = parser.parse_args()

    os.makedirs(args.out, exist_ok=True)

    df = pd.read_csv(args.data)
    df = _clean_columns(df)

    results: list[TrainResult] = []

    for label_col in ["schemeCategory", "level"]:
        if label_col in df.columns:
            model, report = _train_text_classifier(df, label_col=label_col, seed=args.seed)
            model_path = os.path.join(args.out, f"scheme_text_{label_col}_clf.joblib")
            metrics_path = os.path.join(args.out, f"scheme_text_{label_col}_metrics.json")
            joblib.dump(model, model_path)
            with open(metrics_path, "w", encoding="utf-8") as f:
                json.dump(report, f, indent=2, ensure_ascii=False)
            results.append(
                TrainResult(
                    task=f"text_classification:{label_col}",
                    model_path=model_path,
                    metrics_path=metrics_path,
                    label_col=label_col,
                    n_rows=int(df.shape[0]),
                )
            )

    vectorizer, matrix, df_out = _train_search_index(df)
    joblib.dump(vectorizer, os.path.join(args.out, "scheme_search_vectorizer.joblib"))
    joblib.dump(matrix, os.path.join(args.out, "scheme_search_matrix.joblib"))
    df_out.to_parquet(os.path.join(args.out, "scheme_search_corpus.parquet"), index=False)
    results.append(
        TrainResult(
            task="scheme_search_index",
            model_path=os.path.join(args.out, "scheme_search_vectorizer.joblib"),
            metrics_path=os.path.join(args.out, "scheme_search_corpus.parquet"),
            label_col="n/a",
            n_rows=int(df.shape[0]),
        )
    )

    print("Saved artifacts:")
    for r in results:
        print(f"- {r.task}: {r.model_path}")


if __name__ == "__main__":
    main()

