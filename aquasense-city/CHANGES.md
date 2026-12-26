# Changes (2026-12-25)

Paths are relative to `aquasense-city/`.

| File | Action | Why |
|---|---|---|
| `.github/workflows/ci.yml` | create | GitHub Actions |
| `backend/.dockerignore` | create | Keeps junk out of images |
| `backend/Dockerfile` | create | Container build |
| `backend/src/main/java/com/aquasense/ml/PredictionRecorder.java` | create | Saves demand forecasts |
| `backend/src/main/java/com/aquasense/reference/LocalityController.java` | create | GET /api/localities |
| `backend/src/main/java/com/aquasense/reference/LocalityResponse.java` | create | GET /api/localities |
| `backend/src/main/resources/db/migration/V3__bengaluru_reference_seed.sql` | create | Bengaluru sample seed + city_corporation column |
| `backend/src/main/resources/static/css/base.css` | create | CSS moved out of index.html |
| `backend/src/main/resources/static/css/home.css` | create | CSS moved out of index.html |
| `backend/src/main/resources/static/css/overrides.css` | create | CSS moved out of index.html |
| `backend/src/main/resources/static/js/app/alerts.js` | create | Script moved out of index.html (same behaviour; wording and stubs cleaned) |
| `backend/src/main/resources/static/js/app/core.js` | create | Script moved out of index.html (same behaviour; wording and stubs cleaned) |
| `backend/src/main/resources/static/js/app/dashboard.js` | create | Script moved out of index.html (same behaviour; wording and stubs cleaned) |
| `backend/src/main/resources/static/js/app/data.js` | create | Locality code fix (electronic_city), labelled sample data |
| `backend/src/main/resources/static/js/app/demand.js` | create | Script moved out of index.html (same behaviour; wording and stubs cleaned) |
| `backend/src/main/resources/static/js/app/flood.js` | create | Script moved out of index.html (same behaviour; wording and stubs cleaned) |
| `backend/src/main/resources/static/js/app/hero.js` | create | Script moved out of index.html (same behaviour; wording and stubs cleaned) |
| `backend/src/main/resources/static/js/app/main.js` | create | Script moved out of index.html (same behaviour; wording and stubs cleaned) |
| `backend/src/main/resources/static/js/app/map.js` | create | Script moved out of index.html (same behaviour; wording and stubs cleaned) |
| `backend/src/main/resources/static/js/app/router.js` | create | Script moved out of index.html (same behaviour; wording and stubs cleaned) |
| `backend/src/main/resources/static/js/auth/dom.js` | create | DOM helpers / profile+admin split from auth.js |
| `backend/src/main/resources/static/js/auth/profile.js` | create | DOM helpers / profile+admin split from auth.js |
| `backend/src/main/resources/static/js/reference.js` | create | Loads DB localities after sign-in |
| `backend/src/main/resources/static/js/status.js` | create | Dismissible error notice with Retry |
| `backend/src/test/java/com/aquasense/common/MlErrorMappingTest.java` | create | 401 mapping test |
| `backend/src/test/js/static.test.js` | create | Frontend guard checks |
| `docs/bengaluru-context.md` | create | Updated / new documentation |
| `docs/legacy/README.md` | create | Docker start, corrected counts/status |
| `ml-service/.dockerignore` | create | Keeps junk out of images |
| `ml-service/Dockerfile` | create | Container build |
| `scripts/check_contract.py` | create | Java/Python/locality parity |
| `.gitignore` | replace | More ignores |
| `README.md` | replace | Docker start, corrected counts/status |
| `backend/src/main/java/com/aquasense/common/GlobalExceptionHandler.java` | replace | ML 401/403 no longer signs users out |
| `backend/src/main/java/com/aquasense/domain/Locality.java` | replace | city_corporation field |
| `backend/src/main/java/com/aquasense/ml/DemandPredictionController.java` | replace | Calls the recorder |
| `backend/src/main/java/com/aquasense/ml/MlClient.java` | replace | Unreadable ML answer -> 502 |
| `backend/src/main/java/com/aquasense/ml/dto/DemandPredictResponse.java` | replace | Model origin/trained-at fields |
| `backend/src/main/java/com/aquasense/ml/dto/DemandTrainingRecord.java` | replace | Validation matches Python |
| `backend/src/main/resources/static/css/auth.css` | replace | Outage notice style |
| `backend/src/main/resources/static/index.html` | replace | Split into modules; municipal wording; small outage notice replaces the server banner |
| `backend/src/main/resources/static/js/api.js` | replace | Announces network/5xx errors; adds localities call |
| `backend/src/main/resources/static/js/auth.js` | replace | Now only session, sign-in dialog and route guard; banner removed |
| `backend/src/test/java/com/aquasense/domain/SqlSchemaReader.java` | replace | Reads V3 columns |
| `backend/src/test/java/com/aquasense/ml/MlClientTest.java` | replace | New fields |
| `backend/src/test/java/com/aquasense/persistence/SchemaValidationIT.java` | replace | Expects 3 migrations |
| `docker-compose.yml` | replace | Full stack with health checks |
| `docs/ai-integration.md` | replace | Updated / new documentation |
| `docs/api-contract-ml.md` | replace | Updated / new documentation |
| `docs/architecture.md` | replace | Updated / new documentation |
| `ml-service/app/demand_ml.py` | replace | Warns on unknown locality |
| `ml-service/app/schemas.py` | replace | Same two response fields |
| `ml-service/data/demo_training.json` | replace | Regenerated synthetic sample |
| `ml-service/scripts/generate_demo_dataset.py` | replace | 12 localities, source/date metadata |
| `ml-service/tests/test_demand_ml.py` | replace | Unknown-locality test |
| `ml-service/.pytest_cache`, `ml-service/app/__pycache__`, `ml-service/app/routers/__pycache__`, `ml-service/tests/__pycache__` | delete | Cache files |

## Test in stages (PowerShell, from `aquasense-city`)
Stage 1, Python (no database): `cd ml-service; pip install -r requirements.txt; pytest -q` -> 14 passed. Then `cd ..; python scripts/check_contract.py` -> contract OK.

Stage 2, frontend (Node): `node backend/src/test/js/api.test.js` -> 10 passed; `node backend/src/test/js/static.test.js` -> passed.

Stage 3, Java: `cd backend; mvn test` (no database), then `mvn verify` (MySQL running). Not yet run on these changes.

Stage 4, Docker: `cd ..; docker compose up -d --build; docker compose ps` -> all healthy.

Stage 5, browser: retrain the model (README), sign in, run a forecast, then check `SELECT COUNT(*) FROM ml_predictions;` went up.
Stop the ML service and predict again: you should see an inline error with "Try again".

## QA pass (2026-12-25)
| File (under `aquasense-city/`) | Action |
|---|---|
| `e2e/smoke.js`, `e2e/package.json`, `e2e/package-lock.json` | create |
| `backend/src/test/java/com/aquasense/ml/DemandForecastIT.java` | create |
| `static/index.html`, `static/js/{status,reference,auth}.js`, `static/js/app/{demand,map}.js` | replace |
| `common/GlobalExceptionHandler.java`, `ml/MlClient.java`, `reference/LocalityController.java`, `reference/LocalityResponse.java` | replace |
| `MlClientTest.java`, `MlErrorMappingTest.java` | replace |
| `docker-compose.yml`, `.github/workflows/ci.yml`, `README.md`, `docs/api-contract-ml.md` | replace |

(`static/` means `backend/src/main/resources/static/`; short Java paths are under `backend/src/main/java/com/aquasense/`.)

### Test the browser checks
`cd e2e; npm ci; npx playwright install chromium; node smoke.js` uses a fake API, so it needs no Java or MySQL.
If Chromium cannot be downloaded, set `CHROMIUM_PATH` to an installed Chrome or Edge.
The database-persistence check only runs against the real stack: see the `full-stack` job in `ci.yml` for the variables.
