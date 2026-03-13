from __future__ import annotations

from fastapi import APIRouter, Query

from ..services.schemes import recommend_schemes


router = APIRouter()


@router.get("/recommend")
def recommend(
    query: str = Query(..., description="Free-text description of beneficiary situation"),
    top_k: int = Query(5, ge=1, le=20),
) -> dict:
    """
    Recommend schemes based on beneficiary profile using the trained TF-IDF model.
    """
    schemes = recommend_schemes(query=query, top_k=top_k)
    return {"count": len(schemes), "schemes": schemes}

