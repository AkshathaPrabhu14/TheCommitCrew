import argparse
import os

import joblib
import numpy as np
import pandas as pd
import sys


def _load_artifacts(models_dir: str):
    vectorizer = joblib.load(os.path.join(models_dir, "scheme_search_vectorizer.joblib"))
    matrix = joblib.load(os.path.join(models_dir, "scheme_search_matrix.joblib"))
    corpus = pd.read_parquet(os.path.join(models_dir, "scheme_search_corpus.parquet"))
    return vectorizer, matrix, corpus


def search(models_dir: str, query: str, top_k: int = 5) -> pd.DataFrame:
    vectorizer, matrix, corpus = _load_artifacts(models_dir)
    qv = vectorizer.transform([query])
    scores = (matrix @ qv.T).toarray().ravel()
    top_idx = np.argsort(-scores)[:top_k]
    out = corpus.iloc[top_idx].copy()
    out.insert(0, "score", scores[top_idx])
    return out


def main() -> None:
    if hasattr(sys.stdout, "reconfigure"):
        try:
            sys.stdout.reconfigure(encoding="utf-8")
        except Exception:
            pass

    parser = argparse.ArgumentParser(description="Search relevant welfare schemes (TF-IDF).")
    parser.add_argument("--models", default=os.path.join(os.path.dirname(__file__), "models"))
    parser.add_argument("--query", required=True)
    parser.add_argument("--top-k", type=int, default=5)
    args = parser.parse_args()

    df = search(args.models, args.query, args.top_k)
    cols = [c for c in ["score", "scheme_name", "schemeCategory", "level", "eligibility", "benefits"] if c in df.columns]
    print(df[cols].to_string(index=False))


if __name__ == "__main__":
    main()

