from __future__ import annotations

from fastapi import APIRouter
from pydantic import BaseModel, Field

from ..simulation.engine import run_scenario, SimulationConfig


router = APIRouter()


class SimulationRequest(BaseModel):
    scheme_id: str
    months: int = Field(12, ge=1, le=120)
    initial_budget: float = 1_000_000.0
    leakage_control_strength: float = Field(0.5, ge=0.0, le=1.0)


@router.post("/run")
def run_simulation(payload: SimulationRequest) -> dict:
    config = SimulationConfig(
        scheme_id=payload.scheme_id,
        months=payload.months,
        initial_budget=payload.initial_budget,
        leakage_control_strength=payload.leakage_control_strength,
    )
    result = run_scenario(config)
    return result

