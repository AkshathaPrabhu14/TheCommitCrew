from __future__ import annotations

from collections import defaultdict, deque
from dataclasses import dataclass
from datetime import datetime, timedelta, timezone
from typing import Deque


@dataclass(frozen=True)
class Alert:
    ts: datetime
    severity: str  # low/medium/high
    alert_type: str
    message: str
    state: str | None = None
    district: str | None = None
    scheme_id: str | None = None


_alerts: Deque[Alert] = deque(maxlen=200)
_recent_apps: Deque[dict] = deque(maxlen=5000)  # recent application events for spike detection


def _now() -> datetime:
    return datetime.now(timezone.utc)


def record_application_event(event: dict) -> None:
    """
    event keys (best effort):
    - ts (datetime) optional
    - state, district, scheme_id, applicant_id
    - bank_account_hash (optional)
    - fraud_risk (float) optional
    - eligibility_status (str) optional
    """
    e = dict(event)
    e["ts"] = e.get("ts") or _now()
    _recent_apps.append(e)


def add_alert(alert: Alert) -> None:
    _alerts.appendleft(alert)


def get_recent_alerts(limit: int = 50) -> list[Alert]:
    return list(_alerts)[: max(1, min(limit, 200))]


def evaluate_alerts() -> None:
    """
    Rule-based “smart alert system” for hackathon demo.

    Alerts:
    - Sudden spike in applications from a district
    - Same bank account used by multiple beneficiaries
    - Abnormal fund withdrawal pattern (proxy using fraud_risk + very high amounts)
    """
    now = _now()
    window = now - timedelta(minutes=10)
    recent = [e for e in _recent_apps if e["ts"] >= window]
    if not recent:
        return

    # 1) Spike detection per district
    per_district = defaultdict(int)
    for e in recent:
        key = (e.get("state") or "", e.get("district") or "")
        per_district[key] += 1
    for (state, district), cnt in per_district.items():
        if district and cnt >= 8:
            add_alert(
                Alert(
                    ts=now,
                    severity="high",
                    alert_type="application_spike",
                    message=f"Sudden spike: {cnt} applications in last 10 minutes from {district}, {state}.",
                    state=state,
                    district=district,
                )
            )

    # 2) Same bank account used multiple times in window
    bank_to_applicants = defaultdict(set)
    for e in recent:
        bank = e.get("bank_account_hash")
        applicant = e.get("applicant_id")
        if bank and applicant:
            bank_to_applicants[bank].add(applicant)
    for bank, applicants in bank_to_applicants.items():
        if len(applicants) >= 3:
            add_alert(
                Alert(
                    ts=now,
                    severity="high",
                    alert_type="shared_bank_account",
                    message=f"Same bank account hash used by {len(applicants)} applicants in last 10 minutes.",
                )
            )

    # 3) Abnormal withdrawal / transaction pattern proxy (demo):
    # if many high-risk apps appear together, notify auditors
    high_risk = [e for e in recent if float(e.get("fraud_risk") or 0.0) >= 0.7]
    if len(high_risk) >= 5:
        add_alert(
            Alert(
                ts=now,
                severity="medium",
                alert_type="high_risk_cluster",
                message=f"{len(high_risk)} high-risk applications detected in last 10 minutes (fraud_risk >= 0.7).",
            )
        )

