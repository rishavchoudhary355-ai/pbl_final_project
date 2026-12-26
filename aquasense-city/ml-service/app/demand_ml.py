"""Training and inference utilities for the AquaSense water-demand model."""
from __future__ import annotations

import json
import logging
import os
import tempfile
from datetime import date, datetime, timedelta, timezone
from pathlib import Path
from typing import Any

import joblib
import numpy as np
import pandas as pd
from sklearn.compose import ColumnTransformer
from sklearn.ensemble import ExtraTreesRegressor, RandomForestRegressor
from sklearn.impute import SimpleImputer
from sklearn.linear_model import Ridge
from sklearn.metrics import mean_absolute_error, mean_squared_error, r2_score
from sklearn.pipeline import Pipeline
from sklearn.preprocessing import OneHotEncoder, StandardScaler

log = logging.getLogger(__name__)

NUMERIC_FEATURES = ["populationEstimate", "rainfallMm", "temperatureC", "previousDemandMl", "year", "month", "dayOfWeek", "dayOfYear"]
CATEGORICAL_FEATURES = ["localityCode"]
FEATURES = CATEGORICAL_FEATURES + NUMERIC_FEATURES


def _feature_frame(records: list[dict[str, Any]]) -> pd.DataFrame:
    # Training records derive a one-day demand lag from the previous calendar day's
    # observed demand. Prediction requests can supply previousDemandMl directly.
    observed = {}
    parsed_dates = []
    for record in records:
        raw_date = record.get("recordDate", record.get("targetDate"))
        d = date.fromisoformat(str(raw_date)[:10]) if not isinstance(raw_date, date) else raw_date
        parsed_dates.append(d)
        if record.get("demandMl") is not None:
            observed[(str(record["localityCode"]).strip().lower(), d)] = float(record["demandMl"])

    rows = []
    for record, d in zip(records, parsed_dates):
        locality = str(record["localityCode"]).strip().lower()
        lag = record.get("previousDemandMl")
        if lag is None:
            lag = observed.get((locality, d - timedelta(days=1)))
        rows.append({
            "localityCode": locality,
            "populationEstimate": record.get("populationEstimate"),
            "rainfallMm": record.get("rainfallMm"),
            "temperatureC": record.get("temperatureC"),
            "previousDemandMl": lag,
            "year": d.year,
            "month": d.month,
            "dayOfWeek": d.weekday(),
            "dayOfYear": d.timetuple().tm_yday,
        })
    return pd.DataFrame(rows, columns=FEATURES)


def _make_pipeline(estimator: Any, scale: bool = False) -> Pipeline:
    numeric_steps = [("imputer", SimpleImputer(strategy="median", keep_empty_features=True))]
    if scale:
        numeric_steps.append(("scaler", StandardScaler()))
    numeric = Pipeline(numeric_steps)
    preprocess = ColumnTransformer([
        ("categorical", Pipeline([
            ("imputer", SimpleImputer(strategy="most_frequent")),
            ("onehot", OneHotEncoder(handle_unknown="ignore")),
        ]), CATEGORICAL_FEATURES),
        ("numeric", numeric, NUMERIC_FEATURES),
    ])
    return Pipeline([("preprocess", preprocess), ("model", estimator)])


def _candidate_models() -> dict[str, Pipeline]:
    return {
        "RandomForestRegressor": _make_pipeline(RandomForestRegressor(
            n_estimators=240, min_samples_leaf=2, max_features=0.9,
            random_state=42, n_jobs=-1
        )),
        "ExtraTreesRegressor": _make_pipeline(ExtraTreesRegressor(
            n_estimators=240, min_samples_leaf=2, max_features=0.9,
            random_state=42, n_jobs=-1
        )),
        "RidgeRegression": _make_pipeline(Ridge(alpha=2.0), scale=True),
    }


def _metrics(actual: np.ndarray, predicted: np.ndarray) -> dict[str, float]:
    return {
        "mae": float(mean_absolute_error(actual, predicted)),
        "rmse": float(np.sqrt(mean_squared_error(actual, predicted))),
        "r2": float(r2_score(actual, predicted)) if len(actual) >= 2 else 0.0,
    }


def train_and_save(records: list[dict[str, Any]], origin: str, model_dir: Path) -> dict[str, Any]:
    if len(records) < 50:
        raise ValueError("At least 50 records are required for training.")
    if len({str(r.get("localityCode", "")).strip().lower() for r in records}) < 1:
        raise ValueError("At least one valid locality is required.")

    frame = _feature_frame(records)
    target = np.asarray([float(r["demandMl"]) for r in records], dtype=float)
    valid = np.isfinite(target) & (target >= 0)
    frame, target = frame.loc[valid].reset_index(drop=True), target[valid]
    if len(target) < 50:
        raise ValueError("At least 50 valid demand records are required after cleaning.")
    if np.unique(target).size < 2:
        raise ValueError("Training demand values must contain at least two distinct values.")

    # Chronological holdout avoids training on later dates and evaluating on earlier dates.
    valid_original_indices = np.flatnonzero(valid).tolist()
    ordered_original = sorted(valid_original_indices, key=lambda i: str(records[i].get("recordDate", "")))
    original_to_frame = {original: position for position, original in enumerate(valid_original_indices)}
    ordered = [original_to_frame[i] for i in ordered_original]
    split = max(1, min(len(ordered) - 1, int(len(ordered) * 0.8)))
    train_idx, test_idx = ordered[:split], ordered[split:]
    if len(test_idx) < 2:
        raise ValueError("Not enough records for a held-out test set; provide more historical records.")

    x_train, x_test = frame.iloc[train_idx], frame.iloc[test_idx]
    y_train, y_test = target[train_idx], target[test_idx]
    candidates = []
    fitted: dict[str, Pipeline] = {}
    for name, model in _candidate_models().items():
        model.fit(x_train, y_train)
        predictions = np.maximum(0.0, model.predict(x_test))
        score = _metrics(y_test, predictions)
        candidates.append({"modelName": name, **score})
        fitted[name] = model

    candidates.sort(key=lambda item: (item["mae"], item["rmse"]))
    best_name = candidates[0]["modelName"]
    best_model = fitted[best_name]
    version = datetime.now(timezone.utc).strftime("%Y%m%dT%H%M%SZ")
    trained_at = datetime.now(timezone.utc).replace(microsecond=0)
    target_dir = model_dir / "demand"
    target_dir.mkdir(parents=True, exist_ok=True)
    model_path = target_dir / "demand_model.joblib"
    meta_path = target_dir / "active.json"

    # Atomic writes prevent the API from seeing a partially-written model.
    with tempfile.NamedTemporaryFile(dir=target_dir, suffix=".joblib", delete=False) as tmp:
        tmp_path = Path(tmp.name)
    try:
        joblib.dump(best_model, tmp_path)
        os.replace(tmp_path, model_path)
    finally:
        tmp_path.unlink(missing_ok=True)

    metadata = {
        "modelName": best_name,
        "version": version,
        "trainedAt": trained_at.isoformat().replace("+00:00", "Z"),
        "trainingDataOrigin": origin,
        "trainingRows": len(train_idx),
        "testRows": len(test_idx),
        "evaluationMetrics": candidates[0] | {},
        "modelFile": model_path.name,
        "featureNames": FEATURES,
    }
    metadata["evaluationMetrics"] = {k: candidates[0][k] for k in ("mae", "rmse", "r2")}
    tmp_meta = meta_path.with_suffix(".json.tmp")
    tmp_meta.write_text(json.dumps(metadata, indent=2), encoding="utf-8")
    os.replace(tmp_meta, meta_path)
    return {
        "modelName": best_name,
        "modelVersion": version,
        "trainedAt": trained_at,
        "trainingRows": len(train_idx),
        "testRows": len(test_idx),
        "trainingDataOrigin": origin,
        "candidates": candidates,
        "evaluationMetrics": metadata["evaluationMetrics"],
    }


def predict_one(request: Any, model_dir: Path) -> dict[str, Any]:
    meta_path = model_dir / "demand" / "active.json"
    if not meta_path.is_file():
        raise FileNotFoundError("No trained water-demand model exists yet.")
    metadata = json.loads(meta_path.read_text(encoding="utf-8"))
    model_path = model_dir / "demand" / metadata.get("modelFile", "demand_model.joblib")
    if not model_path.is_file():
        raise FileNotFoundError("The model metadata exists but the trained model file is missing.")
    model = joblib.load(model_path)
    record = {
        "localityCode": request.locality_code,
        "targetDate": request.target_date,
        "populationEstimate": request.population_estimate,
        "rainfallMm": request.rainfall_mm,
        "temperatureC": request.temperature_c,
        # Preserve the caller-supplied lag feature. Previously this field was
        # accepted by the API but silently omitted before inference.
        "previousDemandMl": request.previous_demand_ml,
    }
    features = _feature_frame([record])
    prediction = max(0.0, float(model.predict(features)[0]))

    importances: dict[str, float] | None = None
    estimator = model.named_steps.get("model")
    if hasattr(estimator, "feature_importances_"):
        names = model.named_steps["preprocess"].get_feature_names_out()
        raw = estimator.feature_importances_
        grouped: dict[str, float] = {}
        for name, value in zip(names, raw):
            source = str(name).split("__", 1)[-1]
            if source.startswith("localityCode_"):
                key = "localityCode"
            else:
                key = source
            grouped[key] = grouped.get(key, 0.0) + float(value)
        total = sum(grouped.values())
        importances = {k: v / total for k, v in grouped.items()} if total else grouped

    trained_at = metadata.get("trainedAt")
    note = f"Trained on {metadata.get('trainingDataOrigin', 'unknown')} data. "
    if metadata.get("trainingDataOrigin") == "SYNTHETIC_DEMO":
        note += "Demonstration only: not suitable for operational water planning."
    # Transparent decision-support notes derived from the model output and
    # supplied inputs. This is not a generative LLM and does not replace review.
    insights = [f"The trained model estimates demand at {prediction:.2f} ML for {request.locality_code} on {request.target_date.isoformat()}."]
    if request.previous_demand_ml is not None:
        delta = prediction - request.previous_demand_ml
        pct = (delta / request.previous_demand_ml * 100.0) if request.previous_demand_ml > 0 else None
        if delta > 0.5:
            change = f"about {pct:.1f}%" if pct is not None else f"{delta:.2f} ML"
            insights.append(f"The forecast is above the supplied previous-day demand ({change} higher). Verify storage and distribution plans against current supply records.")
        elif delta < -0.5:
            change = f"about {abs(pct):.1f}%" if pct is not None else f"{abs(delta):.2f} ML"
            insights.append(f"The forecast is below the supplied previous-day demand ({change} lower). Check that the change is consistent with recent meter readings.")
        else:
            insights.append("The forecast is close to the supplied previous-day demand.")
    if request.temperature_c is not None and request.temperature_c >= 35:
        insights.append("High temperature is present in the input conditions; review the forecast alongside recent consumption observations.")
    if request.rainfall_mm is not None and request.rainfall_mm >= 20:
        insights.append("Substantial rainfall is present in the input conditions; verify local weather observations before acting on the forecast.")
    insights.append("Decision support only: compare this estimate with verified demand, reservoir and supply data before operational decisions.")

    encoder = model.named_steps["preprocess"].named_transformers_["categorical"].named_steps["onehot"]
    if str(request.locality_code).strip().lower() not in set(encoder.categories_[0]):
        insights.insert(1, f"The model has no training data for '{request.locality_code}', so this estimate ignores the locality and is especially uncertain.")

    return {
        "trainingDataOrigin": metadata["trainingDataOrigin"],
        "modelTrainedAt": metadata["trainedAt"],
        "predictedDemandMl": prediction,
        "decisionInsights": insights,
        "modelName": metadata["modelName"],
        "modelVersion": metadata["version"],
        "predictedAt": datetime.now(timezone.utc),
        "dataOrigin": "ML_PREDICTION",
        "featureImportances": importances,
        "evaluationMetrics": metadata.get("evaluationMetrics"),
        "note": note.strip(),
    }
