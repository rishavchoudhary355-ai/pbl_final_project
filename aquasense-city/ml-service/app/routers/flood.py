from fastapi import APIRouter, File, UploadFile

from ..errors import MlError
from ..schemas import FloodClassifyResponse

router = APIRouter(tags=["flood images"])


@router.post("/classify", response_model=FloodClassifyResponse)
async def classify(file: UploadFile = File(...)) -> FloodClassifyResponse:
    raise MlError(501, "NOT_IMPLEMENTED", "Flood image classification is implemented in Phase 9.")
