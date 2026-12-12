from dataclasses import dataclass
from pathlib import Path
import os

from dotenv import load_dotenv

load_dotenv(Path(__file__).resolve().parents[2] / ".env")


@dataclass(frozen=True)
class Settings:
    app_name: str = "NOVA AI API"
    api_prefix: str = "/api/v1"
    ai_base_url: str = os.getenv("NOVA_AI_BASE_URL", "").rstrip("/")
    ai_api_key: str = os.getenv("NOVA_AI_API_KEY", "")
    ai_model: str = os.getenv("NOVA_AI_MODEL", "")
    allowed_origins: tuple[str, ...] = tuple(
        origin.strip()
        for origin in os.getenv(
            "NOVA_ALLOWED_ORIGINS",
            "http://localhost:5173,http://127.0.0.1:5173,http://localhost:8000",
        ).split(",")
        if origin.strip()
    )


settings = Settings()
