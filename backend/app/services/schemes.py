from __future__ import annotations

from functools import lru_cache
from pathlib import Path
from typing import Any

import joblib
import numpy as np
import pandas as pd
from scipy.sparse import csr_matrix


PROJECT_ROOT = Path(__file__).resolve().parents[3]
MODELS_DIR = PROJECT_ROOT / "models"


@lru_cache(maxsize=1)
def _load_search_index() -> tuple[Any, csr_matrix, pd.DataFrame] | None:
    """
    Load TF-IDF scheme search artifacts trained by train_scheme_models.py.
    """
    vec_path = MODELS_DIR / "scheme_search_vectorizer.joblib"
    mat_path = MODELS_DIR / "scheme_search_matrix.joblib"
    corpus_path = MODELS_DIR / "scheme_search_corpus.parquet"
    if not (vec_path.exists() and mat_path.exists() and corpus_path.exists()):
        return None
    vectorizer = joblib.load(vec_path)
    matrix = joblib.load(mat_path)
    corpus = pd.read_parquet(corpus_path)
    return vectorizer, matrix, corpus


def recommend_schemes(
    query: str,
    top_k: int = 5,
) -> list[dict[str, Any]]:
    """
    Return top-k schemes relevant to a free-text query describing the beneficiary.
    """
    bundle = _load_search_index()
    if bundle is None:
        return []
    vectorizer, matrix, corpus = bundle
    qv = vectorizer.transform([query])
    scores = (matrix @ qv.T).toarray().ravel()
    if not np.any(scores):
        return []
    top_idx = np.argsort(-scores)[:top_k]
    subset = corpus.iloc[top_idx].copy()
    subset.insert(0, "score", scores[top_idx])
    results: list[dict[str, Any]] = []
    for row in subset.to_dict(orient="records"):
        results.append(
            {
                "score": float(row.get("score", 0.0)),
                "scheme_name": row.get("scheme_name"),
                "schemeCategory": row.get("schemeCategory"),
                "level": row.get("level"),
                "eligibility": row.get("eligibility"),
                "benefits": row.get("benefits"),
                "tags": row.get("tags"),
            }
        )
    return results

