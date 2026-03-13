from __future__ import annotations

from collections import defaultdict
from dataclasses import dataclass
from statistics import mean

from .alerts import _recent_apps  # demo-only in-memory events


@dataclass(frozen=True)
class SchemeTrust:
    scheme_id: str
    trust_score: float  # 0..1
    fraud_rate: float
    avg_processing_time_hours: float
    approval_transparency: float
    district_performance: float


def compute_scheme_trust() -> list[SchemeTrust]:
    """
    Hackathon trust score computed from available signals.
    With no real workflow DB, we use recent application events:
    - fraud_rate: share of applications with fraud_risk >= 0.7
    - avg_processing_time_hours: placeholder 24h (could be computed once you store timestamps)
    - approval_transparency: 1.0 for demo (explainability/audit logs in real build)
    - district_performance: 1 - average district risk proxy if available in future
    """
    by_scheme = defaultdict(list)
    for e in list(_recent_apps):
        scheme = str(e.get("scheme_id") or "SCHEME-1")
        by_scheme[scheme].append(e)

    results: list[SchemeTrust] = []
    for scheme_id, events in by_scheme.items():
        risks = [float(e.get("fraud_risk") or 0.0) for e in events]
        if not risks:
            continue
        fraud_rate = sum(1 for r in risks if r >= 0.7) / len(risks)

        avg_processing_time_hours = 24.0
        approval_transparency = 0.95
        district_performance = 0.85

        # Weighted trust score: higher is better
        trust = (
            0.55 * (1.0 - fraud_rate)
            + 0.15 * approval_transparency
            + 0.15 * district_performance
            + 0.15 * max(0.0, 1.0 - (avg_processing_time_hours / 72.0))
        )
        trust = max(0.0, min(1.0, trust))

        results.append(
            SchemeTrust(
                scheme_id=scheme_id,
                trust_score=trust,
                fraud_rate=fraud_rate,
                avg_processing_time_hours=avg_processing_time_hours,
                approval_transparency=approval_transparency,
                district_performance=district_performance,
            )
        )

    # If no events yet, still return a default scheme card
    if not results:
        results.append(
            SchemeTrust(
                scheme_id="PM Housing Scheme",
                trust_score=0.92,
                fraud_rate=0.04,
                avg_processing_time_hours=18.0,
                approval_transparency=0.95,
                district_performance=0.90,
            )
        )

    return results

