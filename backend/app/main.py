from __future__ import annotations

from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware

from .routers import applications, fraud, transparency, simulation, blockchain, leakage, geo, alerts, trust, schemes


def create_app() -> FastAPI:
    app = FastAPI(
        title="GovGuard AI Backend",
        version="0.1.0",
        description="AI-powered governance platform backend (welfare fraud, leakage, transparency)",
    )

    app.add_middleware(
        CORSMiddleware,
        allow_origins=["*"],
        allow_credentials=True,
        allow_methods=["*"],
        allow_headers=["*"],
    )

    @app.get("/health", tags=["meta"])
    def health() -> dict:
        return {"status": "ok"}

    app.include_router(applications.router, prefix="/api/v1/applications", tags=["applications"])
    app.include_router(fraud.router, prefix="/api/v1/fraud", tags=["fraud"])
    app.include_router(transparency.router, prefix="/api/v1/transparency", tags=["transparency"])
    app.include_router(leakage.router, prefix="/api/v1/leakage", tags=["leakage"])
    app.include_router(geo.router, prefix="/api/v1/geo", tags=["geo"])
    app.include_router(alerts.router, prefix="/api/v1/alerts", tags=["alerts"])
    app.include_router(trust.router, prefix="/api/v1/trust", tags=["trust"])
    app.include_router(simulation.router, prefix="/api/v1/simulation", tags=["simulation"])
    app.include_router(blockchain.router, prefix="/api/v1/blockchain", tags=["blockchain"])
    app.include_router(schemes.router, prefix="/api/v1/schemes", tags=["schemes"])

    return app


app = create_app()

