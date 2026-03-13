from __future__ import annotations

from dataclasses import dataclass


@dataclass
class ApplicationRiskInput:
    income: float
    household_size: int
    district: str
    agent_id: str | None = None
    district_risk_score: float | None = None
    past_fraud_rate: float | None = None
    agent_risk_score: float | None = None


def score_application_risk(features: ApplicationRiskInput) -> float:
    """
    Simple heuristic risk scorer that mimics a trained model.

    This will later be replaced by a real ML model loaded from artifacts.
    """
    score = 0.0

    # Income per capita: unusually high income relative to typical beneficiaries
    income_per_capita = features.income / max(features.household_size, 1)
    if income_per_capita > 50000:
        score += 0.3
    elif income_per_capita > 25000:
        score += 0.15

    # District risk prior
    if features.district_risk_score is not None:
        score += 0.4 * features.district_risk_score

    # Applicant past fraud history
    if features.past_fraud_rate is not None:
        score += 0.4 * features.past_fraud_rate

    # Agent risk
    if features.agent_risk_score is not None:
        score += 0.3 * features.agent_risk_score

    # Clamp into [0,1]
    score = max(0.0, min(1.0, score))
    return score

