from __future__ import annotations

from dataclasses import dataclass


@dataclass
class SimulationConfig:
    scheme_id: str
    months: int
    initial_budget: float
    leakage_control_strength: float  # 0 (no controls) .. 1 (strong controls)


def run_scenario(config: SimulationConfig) -> dict:
    """
    Very simple digital twin stub.

    Models budget flowing from government -> districts -> banks -> beneficiaries,
    with leakage depending on control strength.
    """
    # Assume base leakage rate 20% without controls.
    base_leakage_rate = 0.20
    effective_leakage_rate = base_leakage_rate * (1.0 - 0.7 * config.leakage_control_strength)

    total_leakage = config.initial_budget * effective_leakage_rate
    total_to_beneficiaries = config.initial_budget - total_leakage

    return {
        "scheme_id": config.scheme_id,
        "months": config.months,
        "initial_budget": config.initial_budget,
        "effective_leakage_rate": round(effective_leakage_rate, 4),
        "total_leakage": round(total_leakage, 2),
        "total_to_beneficiaries": round(total_to_beneficiaries, 2),
    }

