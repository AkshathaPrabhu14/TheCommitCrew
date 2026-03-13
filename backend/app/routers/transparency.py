from __future__ import annotations

from fastapi import APIRouter

from ..services.transparency_metrics import (
    compute_fund_aggregates,
    compute_risk_counts,
    compute_beneficiaries_approved,
)

router = APIRouter()


@router.get("/summary")
def get_summary() -> dict:
    funds = compute_fund_aggregates()
    risk = compute_risk_counts()
    return {
        "total_funds_released": funds["total_funds_released"],
        "total_funds_to_beneficiaries": funds["total_funds_to_beneficiaries"],
        "beneficiaries_approved": compute_beneficiaries_approved(),
        "verification": {
            "blockchain_verified_share": funds["blockchain_verified_share"],
            "on_chain_transactions": funds["on_chain_transactions"],
            "off_chain_transactions": funds["off_chain_transactions"],
        },
        "risk": risk,
        "data_sources": {
            "funds": "PaySim (PS_20174392719_1491204439457_log.csv) aggregates",
            "district_risk": "District leakage model predictions",
        },
    }

