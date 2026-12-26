# AquaSense City - Smart Urban Water & Flood Management

Student project for Bengaluru (GBA area). Accounts, login and demand forecasting work through the backend; dashboard, map, alerts and flood widgets use labelled sample data. Not an official GBA or BWSSB service. See `docs/architecture.md`, `docs/bengaluru-context.md`.

## Quick start with Docker
```powershell
copy .env.example .env     # set DB_PASSWORD and ML_API_KEY
docker compose up -d --build
docker compose ps          # all three should become "healthy"
```
Train the model (once; it is kept in a Docker volume):
```powershell
$apiKey = (Get-Content .env | Where-Object { $_ -match '^ML_API_KEY=' } | Select-Object -First 1) -replace '^ML_API_KEY=', ''
Invoke-RestMethod -Uri 'http://localhost:8000/v1/demand/train' -Method Post -Headers @{ 'X-ML-API-Key' = $apiKey } -ContentType 'application/json' -InFile 'ml-service/data/demo_training.json'
```
Until you train it, forecasts answer "No demand model has been trained yet" (this is expected on first boot).
Then open http://localhost:8080. Without Docker, follow the steps below.

## 1. Install once (Windows)
* JDK 17 or newer (`java -version`)
* Maven 3.9+ (`mvn -v`) - IntelliJ also has a bundled Maven you can use
* MySQL 8.0+ (or Docker Desktop, then `docker compose up -d mysql` in this folder)
* Python 3.10+ (`python --version`)

## 2. Configure
```powershell
cd aquasense-city
copy .env.example .env
notepad .env        # set DB_PASSWORD and ML_API_KEY (any long random text; one value for both services)
```
If you do not use Docker, create the database once (use your own MySQL password when asked):
```powershell
mysql -u root -p -e "CREATE DATABASE IF NOT EXISTS aquasense CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"
```

## 3. Start the ML service (terminal 1)
```powershell
cd ml-service
python -m venv .venv
.\.venv\Scripts\Activate.ps1
pip install -r requirements.txt
pytest -q
uvicorn app.main:create_app --factory --host 127.0.0.1 --port 8000
```
If PowerShell blocks the activate script, run `Set-ExecutionPolicy -Scope CurrentUser RemoteSigned` once.

## 4. Train the water-demand ML model (after starting the ML service)

The repository has no measured water-consumption dataset. For a local demonstration only, generate a clearly-labelled synthetic dataset (not real Bengaluru measurements):

```powershell
# Open a separate PowerShell terminal at the project root
cd ml-service
.\.venv\Scripts\Activate.ps1
python scripts/generate_demo_dataset.py --days 365 --output data/demo_training.json
```

This creates 4,380 synthetic records across the twelve sample localities. Train and compare Random Forest, Extra Trees and Ridge Regression through the existing authenticated API contract:

```powershell
$apiKey = (Get-Content ..\.env | Where-Object { $_ -match '^ML_API_KEY=' } | Select-Object -First 1) -replace '^ML_API_KEY=', ''
$headers = @{ 'X-ML-API-Key' = $apiKey }
Invoke-RestMethod -Uri 'http://localhost:8000/v1/demand/train' -Method Post -Headers $headers -ContentType 'application/json' -InFile 'data/demo_training.json'
```

The response reports each candidate's held-out MAE, RMSE and R², and identifies the model selected by lowest MAE. The winning pipeline and metadata are saved under `ml-service/models/demand/`. Check `http://localhost:8000/health`; `demandModel.available` should now be `true`.

Test a prediction (adjust the locality/date/features as needed):

```powershell
$prediction = @{ localityCode='whitefield'; targetDate='2026-12-13'; populationEstimate=210000; rainfallMm=2.0; temperatureC=30.0; previousDemandMl=25.4 } | ConvertTo-Json
Invoke-RestMethod -Uri 'http://localhost:8000/v1/demand/predict' -Method Post -Headers $headers -ContentType 'application/json' -Body $prediction
```

**Important:** Synthetic data is only for demonstrating the end-to-end training and inference workflow. Its scores and predictions are not evidence of real-world accuracy and must not be used for water-supply operations. For meaningful forecasts, replace it with quality-checked historical daily demand records and set `trainingDataOrigin` to the truthful source label (for example `HISTORICAL`). Keep the same JSON field names and at least 50 records.

Run the expanded tests from `ml-service` with `pytest -q`; they cover authentication, model comparison, model persistence, health status and prediction.

## 5. Start the backend (terminal 2)
```powershell
cd backend
mvn test
mvn spring-boot:run
```
On startup Spring now runs Flyway (creates the tables) and then Hibernate **validates** that all 18 entities match those tables. If they do not match, the app stops with a clear "Schema-validation" error instead of starting with a broken database layer.

### Three kinds of tests
| Command | What runs | Needs MySQL? |
|---|---|---|
| `mvn test` | 23 fast tests: ML client (mock server), entity-vs-SQL and enum-vs-SQL guards, password rules, BCrypt hashing, user principal | No |
| `mvn verify` | The 23 above plus 49 database/web tests (`*IT.java`): Hibernate validation, persistence, registration, duplicate email, login, lockout, logout, session expiry (simulated), citizen/admin access, private profiles, password change, cookie flags | **Yes** (MySQL 8.0.16 or newer) |
| `node backend\src\test\js\api.test.js` | 9 tests of the frontend API client with a fake browser (optional, needs Node.js 18+) | No |

The database tests use a separate database called `aquasense_test` (created automatically). Your real `aquasense` data is never touched, and most tests roll back their changes. `CookieSettingsIT` starts a real web server and deletes its own test user afterwards. To use another database set `TEST_DB_URL`.

## 6. Check it works
```powershell
curl.exe http://localhost:8000/health
curl.exe http://localhost:8080/api/health
curl.exe -i http://localhost:8080/api/anything
```
Open http://localhost:8080 to see the frontend. The demand forecast form now calls the signed-in Spring API, which forwards to the trained Python ML model; dashboard/map/flood features still contain demo data or placeholders. Once signed in, the Spring endpoint `POST /api/ml/demand/predict` forwards demand requests to the Python model and returns `decisionInsights` alongside the estimate. This endpoint is session-protected; include the CSRF cookie/header for POST requests. The insights are transparent rule-based decision support, not a generative AI chatbot.

Expected: ML `/health` shows `"status":"ok"` and both models `"available":false`. Backend `/api/health` shows `"status":"UP"`, database `UP` with `flywayMigrationsApplied: 3`, and mlService `UP`. The last command returns `401`. Stop the Python service and call `/api/health` again: the status becomes `DEGRADED`.

Check the tables:
```powershell
mysql -u root -p aquasense -e "SHOW TABLES;"
```
You should see 19 tables (18 from `V1__core_schema.sql` plus `flyway_schema_history`).

## 7. Accounts, login and administrators (Phase 4)

Open http://localhost:8080 , choose **Sign in**, then **Create account**. Accounts are saved in MySQL; passwords are stored only as BCrypt hashes. The session lives in an HttpOnly cookie. Nothing secret is kept in `localStorage` or `sessionStorage`.

**Create the first administrator** (nobody can become an admin through the website):
1. Put these two lines in `.env`, using a strong password (10+ characters, upper, lower, digit):
   ```
   ADMIN_EMAIL=you@example.com
   ADMIN_PASSWORD=Choose-A-Str0ng-One
   ```
2. Start the backend. The log says `Administrator account created for you@example.com`.
3. Delete the `ADMIN_PASSWORD` line from `.env`.
4. Sign in with that email. **My Profile** now shows an "Administration: users" card.

To promote an **existing** user instead (a deliberate database step, the app never does this for you):
```powershell
mysql -u root -p aquasense -e "UPDATE users SET role='ADMIN' WHERE email='someone@example.com';"
```
That person's open sessions end automatically and they sign in again as ADMIN.

**Windows tips**
* The default setting `SESSION_COOKIE_SECURE=false` is correct for `http://localhost`. When the site is served over HTTPS set it to `true`.
* If you test with `curl.exe`, you must send the CSRF cookie and header for POST requests. It is easier to use the website, or read `docs/api-auth.md`.

## 8. Tests and known limitations
`cd ml-service; pytest -q`, `python scripts/check_contract.py`, `node backend/src/test/js/api.test.js`, `node backend/src/test/js/static.test.js`, `cd e2e; npm ci; npx playwright install chromium; node smoke.js` (browser test), `cd backend; mvn verify`. CI runs all of these (`.github/workflows/ci.yml`).

* Registration and lockout messages reveal whether an account exists; lockout is per account only (no IP rate limit).
* No Content-Security-Policy, no email verification or password reset; sessions are lost on restart.
* Flood image classification returns `501`; the page's colour check is not AI.

## Folder map
```
aquasense-city/
  .env.example  .gitignore  docker-compose.yml  README.md
  docs/            architecture.md, api-contract-ml.md, legacy/ (your original standalone HTML, map section updated to the OpenStreetMap embed)
  backend/         pom.xml, src/main/java/com/aquasense/..., src/main/resources/{application.yml, db/migration, static}
  ml-service/      requirements.txt, app/, tests/, models/
```
