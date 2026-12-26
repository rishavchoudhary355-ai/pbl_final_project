from fastapi import APIRouter, Request

from ..demand_ml import predict_one, train_and_save
from ..errors import MlError
from ..model_registry import DEMAND
from ..schemas import (DemandPredictRequest, DemandPredictResponse,
                       DemandTrainRequest, DemandTrainResponse)

router = APIRouter(tags=["water demand"])


@router.post("/predict", response_model=DemandPredictResponse)
def predict(body: DemandPredictRequest, request: Request) -> DemandPredictResponse:
    if not request.app.state.registry.describe(DEMAND).available:
        raise MlError(503, "MODEL_NOT_TRAINED",
                      "No trained water-demand model exists yet. Train one first (POST /v1/demand/train).")
    try:
        result = predict_one(body, request.app.state.settings.model_dir)
    except FileNotFoundError as exc:
        raise MlError(503, "MODEL_NOT_TRAINED", str(exc)) from exc
    except Exception as exc:
        raise MlError(500, "MODEL_INFERENCE_ERROR", "The trained demand model could not generate a prediction.") from exc
    return DemandPredictResponse.model_validate(result)


@router.post("/train", response_model=DemandTrainResponse)
def train(body: DemandTrainRequest, request: Request) -> DemandTrainResponse:
    records = [record.model_dump(by_alias=True) for record in body.records]
    try:
        result = train_and_save(records, body.training_data_origin, request.app.state.settings.model_dir)
    except ValueError as exc:
        raise MlError(422, "TRAINING_DATA_ERROR", str(exc)) from exc
    except Exception as exc:
        raise MlError(500, "MODEL_TRAINING_ERROR", "Demand model training failed. Check the ML service logs.") from exc
    return DemandTrainResponse.model_validate(result)
