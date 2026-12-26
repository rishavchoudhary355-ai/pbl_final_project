"""Settings for the ML service, read from environment variables (and the shared ../.env file)."""
import os
from dataclasses import dataclass
from pathlib import Path

from dotenv import load_dotenv

SERVICE_NAME = "aquasense-ml"
SERVICE_VERSION = "0.1.0"


@dataclass(frozen=True)
class Settings:
    api_key: str
    model_dir: Path
    service_version: str = SERVICE_VERSION

    @classmethod
    def from_env(cls) -> "Settings":
        # ml-service/app/config.py -> project root is two levels above ml-service/app
        root_env = Path(__file__).resolve().parents[2] / ".env"
        if root_env.is_file():
            load_dotenv(root_env)
        return cls(
            api_key=os.environ.get("ML_API_KEY", ""),
            model_dir=Path(os.environ.get("ML_MODEL_DIR", "./models")).resolve(),
        )

    def validate(self) -> None:
        if not self.api_key or self.api_key.startswith("change-me"):
            raise RuntimeError(
                "ML_API_KEY is missing or still the example value. "
                "Set it in the .env file (same value as the Spring Boot side)."
            )
