from __future__ import annotations

from typing import Literal

from fastapi import APIRouter
from pydantic import BaseModel, Field

from ..services.district_risk import get_district_risk_score
from ..services.alerts import record_application_event
from ..services.risk import ApplicationRiskInput, score_application_risk


router = APIRouter()


class ApplicationSubmitRequest(BaseModel):
    applicant_id: str = Field(..., description="Internal applicant or household id")
    scheme_id: str
    district: str
    state: str
    monthly_income_total: float
    household_size: int
    agent_id: str | None = None
    past_fraud_rate: float | None = Field(None, ge=0.0, le=1.0)
    agent_risk_score: float | None = Field(None, ge=0.0, le=1.0)
    bank_account_hash: str | None = Field(None, description="Hashed bank account id for demo alerts")


class ApplicationSubmitResponse(BaseModel):
    application_id: str
    eligibility_status: Literal["eligible", "ineligible", "needs_review"]
    fraud_risk: float
    risk_band: Literal["low", "medium", "high"]
    district_risk: float | None = Field(
        None, description="Predicted leakage risk for the beneficiary's district (0–1)"
    )
    disbursement_strategy: Literal[
        "full_payment", "phased", "enhanced_verification"
    ] = Field(
        ...,
        description=(
            "How funds should be disbursed based on combined fraud + leakage risk."
        ),
    )


@router.post("/", response_model=ApplicationSubmitResponse)
def submit_application(payload: ApplicationSubmitRequest) -> ApplicationSubmitResponse:
    income_per_capita = payload.monthly_income_total / max(payload.household_size, 1)

    # Pull district prior; if unknown, assume moderate prior risk instead of 0
    raw_district_risk = get_district_risk_score(payload.district)
    district_risk = raw_district_risk if raw_district_risk is not None else 0.4

    # Call risk scoring service (uses heuristic + district leakage prior)
    risk = score_application_risk(
        ApplicationRiskInput(
            income=payload.monthly_income_total,
            household_size=payload.household_size,
            district=payload.district,
            agent_id=payload.agent_id,
            district_risk_score=district_risk,
            past_fraud_rate=payload.past_fraud_rate,
            agent_risk_score=payload.agent_risk_score,
        )
    )

    # Map continuous risk into band for UI
    if risk < 0.25:
        band: Literal["low", "medium", "high"] = "low"
    elif risk < 0.6:
        band = "medium"
    else:
        band = "high"

    # Eligibility: combine income rule + AI risk
    if income_per_capita > 40000 or risk >= 0.9:
        eligibility_status: Literal["eligible", "ineligible", "needs_review"] = "ineligible"
    elif income_per_capita > 20000 or risk >= 0.6:
        eligibility_status = "needs_review"
    else:
        eligibility_status = "eligible"

    # Combine fraud + district leakage into an adaptive disbursement strategy
    leakage = district_risk
    if band == "low" and leakage < 0.4:
        strategy: Literal["full_payment", "phased", "enhanced_verification"] = "full_payment"
    elif band == "high" or leakage >= 0.7:
        strategy = "enhanced_verification"
    else:
        strategy = "phased"

    # In a real system, an application_id would come from the database
    application_id = f"APP-{payload.applicant_id}-{payload.scheme_id}"

    # Record event for smart alerts and admin metrics (spikes/shared accounts/etc.)
    record_application_event(
        {
            "state": payload.state,
            "district": payload.district,
            "scheme_id": payload.scheme_id,
            "applicant_id": payload.applicant_id,
            "bank_account_hash": payload.bank_account_hash,
            "fraud_risk": risk,
            "eligibility_status": eligibility_status,
        }
    )

    return ApplicationSubmitResponse(
        application_id=application_id,
        eligibility_status=eligibility_status,
        fraud_risk=risk,
        risk_band=band,
        district_risk=raw_district_risk,
        disbursement_strategy=strategy,
    )

