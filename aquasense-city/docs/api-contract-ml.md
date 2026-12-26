# ML service API contract - version 1

Spring Boot (the main backend) calls the Python service. The browser never calls it directly.

* Base URL: `http://localhost:8000` (setting `ML_SERVICE_URL`)
* Format: JSON, **camelCase** field names
* Auth: every `/v1/**` call needs the header `X-ML-API-Key: <ML_API_KEY>`. `/health` is public.
* Errors: always `{"code": "...", "message": "..."}`
* Java side: `backend/src/main/java/com/aquasense/ml` (`MlClient` + `dto/`)
* Python side: `ml-service/app/schemas.py`
* Data-origin labels used everywhere: `VERIFIED_REAL, EXTERNAL_LIVE, HISTORICAL, SYNTHETIC_DEMO, ML_PREDICTION, CITIZEN_SUBMITTED`

| Method & path | Purpose | Status |
|---|---|---|
| `GET /health` | Is the service up? Are trained models available? | Working |
| `POST /v1/demand/predict` | Predict water demand (ML per day) for one locality/date | Implemented: loads the saved pipeline and returns a prediction plus the actual held-out evaluation metrics. |
| `POST /v1/demand/train` | Train, compare and save demand models | Implemented: compares Random Forest, Extra Trees and Ridge Regression; selects lowest held-out MAE and persists the model. |
| `POST /v1/flood/classify` | Classify an uploaded street photo (multipart field `file`) | Contract only, returns `501`. Phase 9 |

The signed-in browser-facing route is `POST /api/ml/demand/predict` on Spring Boot. Spring forwards the validated request to the protected Python endpoint; the browser must never call port 8000 directly. The response includes `decisionInsights`, a transparent rule-based explanation layer attached to the ML estimate. It is not a generative LLM.

## GET /health
```json
{ "status": "ok", "service": "aquasense-ml", "version": "0.1.0",
  "demandModel": { "available": false, "modelName": null, "version": null, "trainedAt": null },
  "floodModel":  { "available": false, "modelName": null, "version": null, "trainedAt": null } }
```
`available` is true only when a trained model's metadata file exists on disk.

## POST /v1/demand/predict
Request
```json
{ "localityCode": "whitefield", "targetDate": "2026-11-29", "populationEstimate": 210000,
  "rainfallMm": 2.0, "temperatureC": 30.0, "previousDemandMl": 25.4 }
```
Validation: `localityCode` 1-40 chars, `populationEstimate` > 0, `rainfallMm` 0-1000, `temperatureC` -10..55, `previousDemandMl` >= 0. Rainfall, temperature and previous demand are optional. `previousDemandMl` is used as a lag feature when supplied; training derives it from the previous calendar day in the same locality when available.

Response 200
```json
{ "predictedDemandMl": 27.31, "modelName": "RandomForestRegressor", "modelVersion": "20261201T100000Z",
  "predictedAt": "2026-11-29T05:00:00Z", "dataOrigin": "ML_PREDICTION",
  "featureImportances": { "populationEstimate": 0.61, "temperatureC": 0.14 },
  "decisionInsights": ["The trained model estimates demand...", "Decision support only..."],
  "evaluationMetrics": { "mae": 0.0, "rmse": 0.0, "r2": 0.0 },
  "note": "Trained on SYNTHETIC_DEMO data",
  "trainingDataOrigin": "SYNTHETIC_DEMO", "modelTrainedAt": "2026-12-01T10:00:00Z" }
```
The numbers in `evaluationMetrics` above are placeholders to show the shape. The service must only return metrics that were really computed on a held-out test set, otherwise `null`.

## POST /v1/demand/train
Request: `{ "records": [ { "localityCode", "recordDate", "populationEstimate", "demandMl", "supplyMl", "rainfallMm", "temperatureC" } ... at least 50 ], "trainingDataOrigin": "SYNTHETIC_DEMO" }`

Response: model name/version, `trainingRows`, `testRows`, `trainingDataOrigin`, `candidates` (MAE, RMSE, R2 for each compared model) and `evaluationMetrics` of the chosen model.

## POST /v1/flood/classify
`multipart/form-data`, field `file` (JPEG/PNG). Response: `label` (`FLOODED_ROAD | WATERLOGGED_AREA | WET_ROAD | NORMAL_ROAD | UNCERTAIN`), `confidence` 0-1, `modelName`, `modelVersion`, `limitations[]`. Spring Boot validates type and size (max 10 MB) before forwarding.

## Training implementation notes
The demand service uses a chronological 80/20 holdout, compares Random Forest, Extra Trees and Ridge Regression, and selects the lowest-MAE candidate. Metrics are calculated on the held-out portion. `SYNTHETIC_DEMO` is permitted for development only and must not be represented as real measured data. The demo generator is `ml-service/scripts/generate_demo_dataset.py`.

## Error codes
| HTTP | code | Meaning |
|---|---|---|
| 401 | `UNAUTHORIZED` | Missing or wrong `X-ML-API-Key` |
| 422 | `VALIDATION_ERROR` | Request body failed validation |
| 503 | `MODEL_NOT_TRAINED` | No trained model exists yet |
| 501 | `NOT_IMPLEMENTED` | Endpoint planned for a later phase |

### What the browser receives from Spring Boot
The upstream message is only logged; the browser gets a fixed text.

| Situation | HTTP | code |
|---|---|---|
| Python service unreachable or timed out | 503 | `ML_SERVICE_UNAVAILABLE` |
| No trained model (empty `ml-service/models/`, the state on first boot) | 503 | `MODEL_NOT_TRAINED` |
| Other upstream 503 | 503 | `ML_SERVICE_UNAVAILABLE` |
| Wrong `ML_API_KEY` (upstream 401/403) | 502 | `ML_SERVICE_MISCONFIGURED` |
| Empty, incomplete or unreadable answer | 502 | `ML_INVALID_RESPONSE` |
| Upstream 422 | 422 | `ML_REJECTED_INPUT` |
| Endpoint not built (flood) | 501 | `NOT_IMPLEMENTED` |
| Anything else | 502 | `ML_ERROR` |

Flood classification has no Spring route yet, so no flood request reaches this mapping.

`GET /api/localities` (signed in) returns the seeded rows with `dataOrigin`, `sourceName` and `sourceDate`.

## Persistence
Successful demand forecasts are saved to `ml_models` / `ml_predictions` (best effort: a save failure is logged and the forecast is still returned). Flood classification has no Spring route and saves nothing.
