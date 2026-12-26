"""Checks that Java DTOs match the Python schemas, and that locality codes agree everywhere.
Run from the project root:  python scripts/check_contract.py
"""
import re
import sys
sys.dont_write_bytecode = True
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT / "ml-service"))
from app import schemas  # noqa: E402

DTO = ROOT / "backend/src/main/java/com/aquasense/ml/dto"
NAMES = {  # Java record -> Python model
    "DemandPredictRequest": "DemandPredictRequest", "DemandPredictResponse": "DemandPredictResponse",
    "DemandTrainRequest": "DemandTrainRequest", "DemandTrainResponse": "DemandTrainResponse",
    "DemandTrainingRecord": "DemandTrainingRecord", "FloodClassifyResponse": "FloodClassifyResponse",
    "MlErrorBody": "ErrorBody", "MlHealthResponse": "HealthResponse",
    "ModelComparison": "ModelComparison", "ModelInfo": "ModelInfo",
}


def java_fields(name):
    text = (DTO / f"{name}.java").read_text(encoding="utf-8")
    body = text[text.index(f"record {name}(") + len(f"record {name}("):text.rindex(") {")]
    body = re.sub(r"@\w+(\([^()]*\))?", "", body)   # annotations
    body = re.sub(r"<[^<>]*>", "", body)            # generics
    return {part.split()[-1] for part in body.split(",") if part.strip()}


problems = []
for java, python in NAMES.items():
    model = getattr(schemas, python)
    expected = {f.alias or n for n, f in model.model_fields.items()}
    if java_fields(java) != expected:
        problems.append(f"{java}: Java {sorted(java_fields(java))} != Python {sorted(expected)}")


def read(path):
    return (ROOT / path).read_text(encoding="utf-8")


seed = set(re.findall(r"SELECT c\.id, '(\w+)'", read("backend/src/main/resources/db/migration/V3__bengaluru_reference_seed.sql")))
data_js = read("backend/src/main/resources/static/js/app/data.js")
ui = set(re.findall(r"\['(\w+)','[^']+',1[23]\.", data_js))
generator = set(re.findall(r'^    "(\w+)": [\d_]+,', read("ml-service/scripts/generate_demo_dataset.py"), re.M))
if not (seed and seed == ui == generator):
    problems.append(f"locality codes differ: seed={sorted(seed)} ui={sorted(ui)} generator={sorted(generator)}")

print("\n".join(problems) if problems else f"contract OK: {len(NAMES)} DTOs, {len(seed)} localities")
sys.exit(1 if problems else 0)
