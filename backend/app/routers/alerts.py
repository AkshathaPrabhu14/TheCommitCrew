from __future__ import annotations

from fastapi import APIRouter, Query

from ..services.alerts import evaluate_alerts, get_recent_alerts


router = APIRouter()


@router.get("/recent")
def recent_alerts(limit: int = Query(25, ge=1, le=200)) -> dict:
    evaluate_alerts()
    alerts = get_recent_alerts(limit=limit)
    return {
        "count": len(alerts),
        "alerts": [
            {
                "ts": a.ts.isoformat(),
                "severity": a.severity,
                "type": a.alert_type,
                "message": a.message,
                "state": a.state,
                "district": a.district,
                "scheme_id": a.scheme_id,
            }
            for a in alerts
        ],
    }

