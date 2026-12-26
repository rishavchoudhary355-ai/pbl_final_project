"""Integration tests for the demand model training and prediction workflow."""
from datetime import date, timedelta
import json

import pytest
from fastapi.testclient import TestClient

from app.config import Settings
from app.main import create_app

KEY = "test-key-123"
HEADERS = {"X-ML-API-Key": KEY}


def sample_records(count=90):
    start = date(2025, 1, 1)
    records = []
    for i in range(count):
        d = start + timedelta(days=i)
        population = 100000 if i % 2 == 0 else 120000
        records.append({
            "localityCode": "alpha" if i % 2 == 0 else "beta",
            "recordDate": d.isoformat(),
            "populationEstimate": population,
            "demandMl": 10 + population / 20000 + (d.month / 10),
            "supplyMl": 20,
            "rainfallMm": float(i % 8),
            "temperatureC": 25 + float(i % 10),
        })
    return records


@pytest.fixture()
def client(tmp_path):
    return TestClient(create_app(Settings(api_key=KEY, model_dir=tmp_path)))


def test_train_compare_models_and_predict(client):
    response = client.post("/v1/demand/train", headers=HEADERS, json={
        "records": sample_records(), "trainingDataOrigin": "SYNTHETIC_DEMO"
    })
    assert response.status_code == 200, response.text
    body = response.json()
    assert body["trainingRows"] + body["testRows"] == 90
    assert len(body["candidates"]) == 3
    assert body["modelName"] in {item["modelName"] for item in body["candidates"]}
    assert set(body["evaluationMetrics"]) == {"mae", "rmse", "r2"}

    health = client.get("/health").json()
    assert health["demandModel"]["available"] is True

    prediction = client.post("/v1/demand/predict", headers=HEADERS, json={
        "localityCode": "alpha", "targetDate": "2025-04-10",
        "populationEstimate": 100000, "rainfallMm": 2, "temperatureC": 29, "previousDemandMl": 15.5,
    })
    assert prediction.status_code == 200, prediction.text
    predicted = prediction.json()
    assert predicted["predictedDemandMl"] >= 0
    assert predicted["dataOrigin"] == "ML_PREDICTION"
    assert predicted["evaluationMetrics"]["mae"] >= 0


def test_training_requires_at_least_50_records(client):
    response = client.post("/v1/demand/train", headers=HEADERS, json={
        "records": sample_records(49), "trainingDataOrigin": "SYNTHETIC_DEMO"
    })
    assert response.status_code == 422


def test_training_requires_api_key(client):
    response = client.post("/v1/demand/train", json={
        "records": sample_records(), "trainingDataOrigin": "SYNTHETIC_DEMO"
    })
    assert response.status_code == 401


def test_prediction_uses_previous_demand_input(client):
    from app.demand_ml import _feature_frame

    frame = _feature_frame([{
        "localityCode": "alpha", "targetDate": "2025-04-10",
        "populationEstimate": 100000, "rainfallMm": 2, "temperatureC": 29,
        "previousDemandMl": 18.75,
    }])
    assert frame.loc[0, "previousDemandMl"] == 18.75


def test_prediction_returns_decision_insights(client):
    train = client.post("/v1/demand/train", headers=HEADERS, json={
        "records": sample_records(), "trainingDataOrigin": "SYNTHETIC_DEMO"
    })
    assert train.status_code == 200, train.text
    response = client.post("/v1/demand/predict", headers=HEADERS, json={
        "localityCode": "alpha", "targetDate": "2025-04-10",
        "populationEstimate": 100000, "rainfallMm": 25, "temperatureC": 36,
        "previousDemandMl": 18.75,
    })
    assert response.status_code == 200, response.text
    insights = response.json()["decisionInsights"]
    assert len(insights) >= 3
    assert any("previous-day demand" in item for item in insights)
    assert any("High temperature" in item for item in insights)
    assert any("Decision support only" in item for item in insights)


def test_unknown_locality_is_flagged(client):
    client.post("/v1/demand/train", headers=HEADERS, json={
        "records": sample_records(), "trainingDataOrigin": "SYNTHETIC_DEMO"})
    response = client.post("/v1/demand/predict", headers=HEADERS, json={
        "localityCode": "gamma", "targetDate": "2025-04-10", "populationEstimate": 100000})
    body = response.json()
    assert body["trainingDataOrigin"] == "SYNTHETIC_DEMO"
    assert any("no training data" in item for item in body["decisionInsights"])


def test_previous_demand_changes_live_model_prediction(client):
    demo_path = __import__("pathlib").Path(__file__).parents[1] / "data" / "demo_training.json"
    payload = json.loads(demo_path.read_text(encoding="utf-8"))
    trained = client.post("/v1/demand/train", headers=HEADERS, json=payload)
    assert trained.status_code == 200, trained.text
    base = {
        "localityCode": "whitefield", "targetDate": "2026-12-13",
        "populationEstimate": 210000, "rainfallMm": 2, "temperatureC": 30,
    }
    low = client.post("/v1/demand/predict", headers=HEADERS,
                      json={**base, "previousDemandMl": 10.0})
    high = client.post("/v1/demand/predict", headers=HEADERS,
                       json={**base, "previousDemandMl": 40.0})
    assert low.status_code == high.status_code == 200
    assert low.json()["predictedDemandMl"] != high.json()["predictedDemandMl"]
