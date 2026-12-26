"""
AquaSense ML service (FastAPI). Run from the ml-service folder:

    uvicorn app.main:create_app --factory --host 127.0.0.1 --port 8000

Bind to 127.0.0.1 so only Spring Boot on the same machine can reach it.
"""
import logging
from typing import Optional

from fastapi import Depends, FastAPI

from .config import SERVICE_NAME, Settings
from .errors import register_error_handlers
from .model_registry import ModelRegistry
from .routers import demand, flood, health
from .security import require_api_key


def create_app(settings: Optional[Settings] = None) -> FastAPI:
    logging.basicConfig(level=logging.INFO)
    settings = settings or Settings.from_env()
    settings.validate()

    app = FastAPI(title="AquaSense ML Service", version=settings.service_version)
    app.state.settings = settings
    app.state.registry = ModelRegistry(settings.model_dir)

    register_error_handlers(app)
    app.include_router(health.router)
    secured = [Depends(require_api_key)]
    app.include_router(demand.router, prefix="/v1/demand", dependencies=secured)
    app.include_router(flood.router, prefix="/v1/flood", dependencies=secured)
    logging.getLogger(SERVICE_NAME).info("ML service ready; model dir: %s", settings.model_dir)
    return app
