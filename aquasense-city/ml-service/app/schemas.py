"""
API contract (version 1) between Spring Boot and this service. See docs/api-contract-ml.md.
JSON uses camelCase; Python code uses snake_case. The Java records in
backend/src/main/java/com/aquasense/ml/dto must match these models.
"""
from datetime import date, datetime
from typing import Literal, Optional

from pydantic import BaseModel, ConfigDict, Field
from pydantic.alias_generators import to_camel

DataOrigin = Literal[
    "VERIFIED_REAL", "EXTERNAL_LIVE", "HISTORICAL",
    "SYNTHETIC_DEMO", "ML_PREDICTION", "CITIZEN_SUBMITTED",
]
FloodLabel = Literal["FLOODED_ROAD", "WATERLOGGED_AREA", "WET_ROAD", "NORMAL_ROAD", "UNCERTAIN"]


class CamelModel(BaseModel):
    model_config = ConfigDict(alias_generator=to_camel, populate_by_name=True, protected_namespaces=())


class ErrorBody(CamelModel):
    code: str
    message: str


class ModelInfo(CamelModel):
    available: bool = False
    model_name: Optional[str] = None
    version: Optional[str] = None
    trained_at: Optional[datetime] = None


class HealthResponse(CamelModel):
    status: Literal["ok"] = "ok"
    service: str
    version: str
    demand_model: ModelInfo
    flood_model: ModelInfo


# ---------------- water demand ----------------

class DemandPredictRequest(CamelModel):
    locality_code: str = Field(min_length=1, max_length=40)
    target_date: date
    population_estimate: int = Field(gt=0)
    rainfall_mm: Optional[float] = Field(default=None, ge=0, le=1000)
    temperature_c: Optional[float] = Field(default=None, ge=-10, le=55)
    previous_demand_ml: Optional[float] = Field(default=None, ge=0)


class DemandPredictResponse(CamelModel):
    predicted_demand_ml: float
    model_name: str
    model_version: str
    predicted_at: datetime
    data_origin: Literal["ML_PREDICTION"] = "ML_PREDICTION"
    feature_importances: Optional[dict[str, float]] = None
    # Only numbers that were truly calculated on a held-out test set. None otherwise.
    evaluation_metrics: Optional[dict[str, float]] = None
    decision_insights: list[str] = Field(default_factory=list)
    note: Optional[str] = None
    training_data_origin: DataOrigin
    model_trained_at: datetime


class DemandTrainingRecord(CamelModel):
    locality_code: str = Field(min_length=1, max_length=40)
    record_date: date
    population_estimate: Optional[int] = Field(default=None, gt=0)
    demand_ml: float = Field(ge=0)
    supply_ml: Optional[float] = Field(default=None, ge=0)
    rainfall_mm: Optional[float] = Field(default=None, ge=0)
    temperature_c: Optional[float] = Field(default=None, ge=-10, le=55)


class DemandTrainRequest(CamelModel):
    records: list[DemandTrainingRecord] = Field(min_length=50)
    training_data_origin: DataOrigin


class ModelComparison(CamelModel):
    model_name: str
    mae: float
    rmse: float
    r2: float


class DemandTrainResponse(CamelModel):
    model_name: str
    model_version: str
    trained_at: datetime
    training_rows: int
    test_rows: int
    training_data_origin: DataOrigin
    candidates: list[ModelComparison]
    evaluation_metrics: dict[str, float]


# ---------------- flood image ----------------

class FloodClassifyResponse(CamelModel):
    label: FloodLabel
    confidence: float = Field(ge=0, le=1)
    model_name: str
    model_version: str
    limitations: list[str]
