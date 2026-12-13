import base64
import binascii

import httpx
from fastapi import APIRouter, Depends, HTTPException
from pydantic import BaseModel, Field

from app.core.auth import get_current_user
from app.core.config import settings

router = APIRouter(prefix="/images", tags=["image generation"])
MAX_IMAGE_BYTES = 8 * 1024 * 1024


class ImagePrompt(BaseModel):
    prompt: str = Field(min_length=3, max_length=1000)
    size: str = Field(default="1024x1024", pattern=r"^(256x256|512x512|1024x1024)$")


@router.post("/generations")
async def generate_image(request: ImagePrompt, user=Depends(get_current_user)):
    if not settings.image_base_url or not settings.image_model:
        raise HTTPException(status_code=503, detail="Image generation is not configured on this NOVA server.")
    headers = {"Accept": "application/json", "Content-Type": "application/json"}
    if settings.image_api_key:
        headers["Authorization"] = f"Bearer {settings.image_api_key}"
    try:
        async with httpx.AsyncClient(timeout=httpx.Timeout(90.0, connect=10.0), follow_redirects=False) as client:
            response = await client.post(
                f"{settings.image_base_url.rstrip('/')}/images/generations",
                headers=headers,
                json={"model": settings.image_model, "prompt": request.prompt, "size": request.size, "response_format": "b64_json"},
            )
            response.raise_for_status()
            payload = response.json()
        encoded = payload["data"][0]["b64_json"]
        if not isinstance(encoded, str) or len(encoded) > (MAX_IMAGE_BYTES * 4 // 3 + 16):
            raise ValueError("Invalid image payload")
        raw = base64.b64decode(encoded, validate=True)
        if not raw or len(raw) > MAX_IMAGE_BYTES:
            raise ValueError("Invalid image size")
    except (httpx.HTTPError, KeyError, IndexError, TypeError, ValueError, binascii.Error) as exc:
        raise HTTPException(status_code=502, detail="The configured image provider could not complete this request.") from exc
    return {"image_base64": base64.b64encode(raw).decode("ascii"), "media_type": "image/png", "model": settings.image_model}
