"""Knows which trained models exist on disk."""
import json
import logging
from pathlib import Path

from .schemas import ModelInfo

log = logging.getLogger(__name__)
DEMAND = "demand"
FLOOD = "flood"


class ModelRegistry:
    def __init__(self, model_dir: Path):
        self.model_dir = model_dir

    def _meta_path(self, kind: str) -> Path:
        return self.model_dir / kind / "active.json"

    def describe(self, kind: str) -> ModelInfo:
        path = self._meta_path(kind)
        if not path.is_file():
            return ModelInfo(available=False)
        try:
            meta = json.loads(path.read_text(encoding="utf-8"))
            model_file = meta.get("modelFile")
            if model_file and not (path.parent / model_file).is_file():
                return ModelInfo(available=False)
            return ModelInfo(
                available=True,
                model_name=meta.get("modelName"),
                version=meta.get("version"),
                trained_at=meta.get("trainedAt"),
            )
        except (OSError, ValueError, TypeError) as exc:
            log.error("Could not read model metadata %s: %s", path, exc)
            return ModelInfo(available=False)
