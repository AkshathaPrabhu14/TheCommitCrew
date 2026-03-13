from __future__ import annotations

from fastapi import APIRouter, Query

from ..services.geo import list_districts, list_states


router = APIRouter()


@router.get("/states")
def get_states() -> dict:
    return {"states": list_states()}


@router.get("/districts")
def get_districts(state: str = Query(...)) -> dict:
    return {"state": state, "districts": list_districts(state)}

