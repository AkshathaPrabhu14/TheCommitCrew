from __future__ import annotations

from fastapi import APIRouter
from pydantic import BaseModel, Field

from ..services.risk import ApplicationRiskInput, score_application_risk


router = APIRouter()


class FraudScoreRequest(BaseModel):
    income: float = Field(..., description="Monthly household income")
    household_size: int = Field(..., ge=1)
    district_risk_score: float | None = Field(None, ge=0.0, le=1.0)
    past_fraud_rate: float | None = Field(None, ge=0.0, le=1.0)
    agent_risk_score: float | None = Field(None, ge=0.0, le=1.0)


class FraudScoreResponse(BaseModel):
    fraud_probability: float


@router.post("/score", response_model=FraudScoreResponse)
def score_fraud(payload: FraudScoreRequest) -> FraudScoreResponse:
    risk = score_application_risk(
        ApplicationRiskInput(
            income=payload.income,
            household_size=payload.household_size,
            district="",
            district_risk_score=payload.district_risk_score,
            past_fraud_rate=payload.past_fraud_rate,
            agent_risk_score=payload.agent_risk_score,
        )
    )
    return FraudScoreResponse(fraud_probability=risk)

