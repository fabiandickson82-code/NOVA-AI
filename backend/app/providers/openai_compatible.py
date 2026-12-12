import httpx

from app.core.config import settings


class ProviderNotConfiguredError(Exception):
    pass


class ProviderRequestError(Exception):
    pass


async def generate_reply(message: str, history: list[dict[str, str]] | None = None) -> tuple[str, str]:
    """Call an OpenAI-compatible chat completions endpoint without exposing keys to clients."""
    if not settings.ai_base_url or not settings.ai_api_key or not settings.ai_model:
        raise ProviderNotConfiguredError

    url = f"{settings.ai_base_url}/chat/completions"
    headers = {"Authorization": f"Bearer {settings.ai_api_key}"}
    payload = {
        "model": settings.ai_model,
        "messages": [*(history or []), {"role": "user", "content": message}],
        "temperature": 0.7,
    }

    try:
        async with httpx.AsyncClient(timeout=httpx.Timeout(45.0)) as client:
            response = await client.post(url, headers=headers, json=payload)
            response.raise_for_status()
            data = response.json()
        reply = data["choices"][0]["message"]["content"]
        if not isinstance(reply, str) or not reply.strip():
            raise ProviderRequestError
        return reply.strip(), settings.ai_model
    except (httpx.HTTPError, KeyError, IndexError, TypeError, ValueError) as exc:
        raise ProviderRequestError from exc
