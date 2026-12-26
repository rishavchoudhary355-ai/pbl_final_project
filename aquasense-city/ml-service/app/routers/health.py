from fastapi import APIRouter, Request

from ..config import SERVICE_NAME
from ..model_registry import DEMAND, FLOOD
from ..schemas import HealthResponse

router = APIRouter(tags=["health"])


@router.get("/health", response_model=HealthResponse)
def health(request: Request) -> HealthResponse:
    """Public (no API key). Reports whether trained models really exist."""
    registry = request.app.state.registry
    return HealthResponse(
        service=SERVICE_NAME,
        version=request.app.state.settings.service_version,
        demand_model=registry.describe(DEMAND),
        flood_model=registry.describe(FLOOD),
    )
