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
    search_base_url: str = os.getenv("NOVA_SEARCH_BASE_URL", "").rstrip("/")
    image_base_url: str = os.getenv("NOVA_IMAGE_BASE_URL", "").rstrip("/")
    image_api_key: str = os.getenv("NOVA_IMAGE_API_KEY", "")
    image_model: str = os.getenv("NOVA_IMAGE_MODEL", "")
    admin_user_ids: tuple[str, ...] = tuple(item.strip() for item in os.getenv("NOVA_ADMIN_USER_IDS", "").split(",") if item.strip())
    admin_emails: tuple[str, ...] = tuple(item.strip().lower() for item in os.getenv("NOVA_ADMIN_EMAILS", "").split(",") if item.strip())
    allowed_hosts: tuple[str, ...] = tuple(item.strip() for item in os.getenv("NOVA_ALLOWED_HOSTS", "").split(",") if item.strip())
    allowed_origins: tuple[str, ...] = tuple(
        origin.strip()
        for origin in os.getenv(
            "NOVA_ALLOWED_ORIGINS",
            "http://localhost:5173,http://127.0.0.1:5173,http://localhost:8000",
        ).split(",")
        if origin.strip()
    )


settings = Settings()
