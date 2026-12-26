# AquaSense City — AI/ML integration status

## What is connected now

1. **Water-demand machine learning:** the Python FastAPI service trains and compares Random Forest, Extra Trees and Ridge Regression models. It selects the model with the lowest held-out MAE, saves the trained pipeline and uses it for predictions.
2. **Explainable decision-support insights:** every prediction includes `decisionInsights`. These short explanations are generated from the prediction and the supplied weather/previous-demand inputs. They are transparent rule-based guidance, not a generative LLM and not a substitute for a water engineer.
3. **Java backend integration:** signed-in users call `POST /api/ml/demand/predict`. Spring Boot validates the request and forwards it to the protected Python service. The browser does not call the Python port directly.
4. **Frontend integration:** the Water Demand form calls the Spring API, displays the trained model's estimate, calculates an indicative shortage against the user's entered supply, and displays the decision insights.

## What is not implemented

- There is no ChatGPT/OpenAI/Gemini-style conversational model connected. No external AI provider key is required for the current workflow.
- Flood-image classification remains a planned endpoint and returns HTTP `501 NOT_IMPLEMENTED`. The legacy standalone page's image heuristic is not a trained flood model.
- The dashboard, map, alerts and several other widgets still contain illustrative/sample data.

## Run the integrated demand forecast

0. (Or use `docker compose up -d --build`; see README.)
1. Start MySQL and configure `.env` as described in `README.md`.
2. Start the Python service on `127.0.0.1:8000`.
3. Generate/train the demonstration model using `ml-service/data/demo_training.json` as shown in `README.md`.
4. Start Spring Boot on port `8080`.
5. Open `http://localhost:8080`, create/sign into an account, open **Water Demand**, and run a prediction.

The browser request is `POST /api/ml/demand/predict` and is protected by the normal signed-in session and CSRF controls. Spring forwards it to `POST /v1/demand/predict` with the configured `X-ML-API-Key`.

Example request body:

```json
{
  "localityCode": "whitefield",
  "targetDate": "2026-12-13",
  "populationEstimate": 210000,
  "rainfallMm": 2.0,
  "temperatureC": 30.0,
  "previousDemandMl": 25.4
}
```

The previous-day demand value is passed into the model as a lag feature. Omitting it allows the pipeline's imputer to handle the missing value.

## Validation and limitations

- Python service tests: `cd ml-service && pytest -q`.
- Frontend API client tests: `node backend/src/test/js/api.test.js`.
- Java backend tests: `cd backend && mvn test`.
- The included demo data is synthetic. Its held-out metrics only show that the training/evaluation/persistence/inference workflow executes; they do not establish accuracy for Bengaluru or any real locality.
- For operational use, replace synthetic records with quality-checked historical measured demand and weather data, retrain, validate with a time-based holdout across multiple localities/seasons, and have domain experts review the forecasts.
