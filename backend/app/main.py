"""ShopSort backend: збірка FastAPI-застосунку (routes + error handlers + DI)."""
from __future__ import annotations

from contextlib import asynccontextmanager

from fastapi import FastAPI

from app.api.dependencies import get_service
from app.api.error_handlers import register_error_handlers
from app.api.routes import catalog, classify
from app.core.logging import setup_logging


@asynccontextmanager
async def lifespan(_: FastAPI):
    get_service()  # навчання моделі при старті, а не на першому запиті
    yield


def create_app() -> FastAPI:
    setup_logging()
    app = FastAPI(title="ShopSort API", version="0.5.0", lifespan=lifespan)
    register_error_handlers(app)
    app.include_router(catalog.router)
    app.include_router(classify.router)
    return app


app = create_app()
