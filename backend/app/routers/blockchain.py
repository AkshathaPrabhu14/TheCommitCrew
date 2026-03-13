from __future__ import annotations

from fastapi import APIRouter


router = APIRouter()


@router.get("/stats")
def get_blockchain_stats() -> dict:
    """
    Stub for blockchain-based fund tracking summary.
    """
    return {
        "network": "local-testnet",
        "total_on_chain_volume": 600_000_000,
        "verified_tx_count": 120_000,
        "pending_verification_tx_count": 10_000,
    }

