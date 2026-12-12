from fastapi import APIRouter

from app.core.config import settings

router = APIRouter(prefix="/system", tags=["system"])


@router.get("/provider-status")
async def provider_status() -> dict[str, object]:
    configured = bool(settings.ai_base_url and settings.ai_api_key and settings.ai_model)
    return {
        "configured": configured,
        "provider": "OpenAI-compatible",
        "model": settings.ai_model if configured else None,
        "message": "AI provider is configured." if configured else "AI provider credentials and model are not configured.",
    }
