"""Run from the ml-service folder with:  pytest -q"""
import pytest
from fastapi.testclient import TestClient

from app.config import Settings
from app.main import create_app

KEY = "test-key-123"
HEADERS = {"X-ML-API-Key": KEY}
VALID_PREDICT = {
    "localityCode": "whitefield", "targetDate": "2026-11-29",
    "populationEstimate": 210000, "rainfallMm": 2.0, "temperatureC": 30.0,
}


@pytest.fixture()
def client(tmp_path):
    app = create_app(Settings(api_key=KEY, model_dir=tmp_path))
    return TestClient(app)


def test_health_is_public_and_reports_no_models(client):
    r = client.get("/health")
    assert r.status_code == 200
    body = r.json()
    assert body["status"] == "ok"
    assert body["demandModel"]["available"] is False
    assert body["floodModel"]["available"] is False


def test_predict_requires_api_key(client):
    assert client.post("/v1/demand/predict", json=VALID_PREDICT).status_code == 401


def test_predict_wrong_key_rejected(client):
    r = client.post("/v1/demand/predict", json=VALID_PREDICT, headers={"X-ML-API-Key": "nope"})
    assert r.status_code == 401
    assert r.json()["code"] == "UNAUTHORIZED"


def test_predict_without_trained_model_is_503_not_a_fake_number(client):
    r = client.post("/v1/demand/predict", json=VALID_PREDICT, headers=HEADERS)
    assert r.status_code == 503
    assert r.json()["code"] == "MODEL_NOT_TRAINED"


def test_predict_validates_input(client):
    bad = dict(VALID_PREDICT, populationEstimate=0, rainfallMm=-5)
    r = client.post("/v1/demand/predict", json=bad, headers=HEADERS)
    assert r.status_code == 422
    assert r.json()["code"] == "VALIDATION_ERROR"


def test_flood_classify_is_honestly_not_implemented_yet(client):
    assert client.post("/v1/flood/classify", files={"file": ("a.jpg", b"x", "image/jpeg")},
                       headers=HEADERS).status_code == 501


def test_settings_reject_example_key(tmp_path):
    with pytest.raises(RuntimeError):
        create_app(Settings(api_key="change-me-to-a-long-random-string", model_dir=tmp_path))
