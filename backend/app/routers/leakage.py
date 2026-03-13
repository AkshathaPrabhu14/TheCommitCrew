from __future__ import annotations

from fastapi import APIRouter

from ..services.leakage import get_district_risks


router = APIRouter()


@router.get("/districts")
def list_district_risks() -> dict:
    """
    Return ML-predicted leakage risk per district, for use in the public dashboard.
    """
    districts = get_district_risks()
    return {
        "count": len(districts),
        "districts": districts,
    }

