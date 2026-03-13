from __future__ import annotations

from fastapi import APIRouter

from ..services.trust import compute_scheme_trust


router = APIRouter()


@router.get("/schemes")
def schemes_trust() -> dict:
    schemes = compute_scheme_trust()
    return {
        "count": len(schemes),
        "schemes": [
            {
                "scheme_id": s.scheme_id,
                "trust_score": s.trust_score,
                "fraud_rate": s.fraud_rate,
                "approval_transparency": s.approval_transparency,
                "avg_processing_time_hours": s.avg_processing_time_hours,
                "district_performance": s.district_performance,
            }
            for s in schemes
        ],
    }

