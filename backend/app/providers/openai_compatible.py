import httpx

from app.core.config import settings


class ProviderNotConfiguredError(Exception):
    pass


class ProviderRequestError(Exception):
    pass


class ModelWithUsage(str):
    def __new__(cls, value: str, usage=None):
        instance = super().__new__(cls, value)
        instance.usage = usage
        return instance


async def generate_reply(
    message: str,
    history: list[dict[str, str]] | None = None,
    *,
    transport: httpx.AsyncBaseTransport | None = None,
) -> tuple[str, str]:
    """Call a hosted or local OpenAI-compatible endpoint; optional credentials stay server-side."""
    base_url = settings.ai_base_url.rstrip("/")
    if not base_url or not settings.ai_model:
        raise ProviderNotConfiguredError

    selected_model = settings.ai_model
    try:
        from app.core.database import get_connection
        with get_connection() as connection:
            active = connection.execute("SELECT model_id FROM ai_models WHERE is_active=1 LIMIT 1").fetchone()
        if active:
            selected_model = active["model_id"]
    except Exception:
        pass

    url = f"{base_url}/chat/completions"
    headers = {
        "Content-Type": "application/json",
        "Accept": "application/json",
    }
    if settings.ai_api_key:
        headers["Authorization"] = f"Bearer {settings.ai_api_key}"
    messages = []
    for item in history or []:
        role = item.get("role")
        content = item.get("content")
        if role in {"user", "assistant", "system"} and isinstance(content, str):
            messages.append({"role": role, "content": content})
    messages.append({"role": "user", "content": message})
    payload = {
        "model": selected_model,
        "messages": messages,
        "temperature": 0.7,
    }

    try:
        async with httpx.AsyncClient(
            timeout=httpx.Timeout(60.0, connect=10.0),
            transport=transport,
        ) as client:
            response = await client.post(url, headers=headers, json=payload)
            response.raise_for_status()
            data = response.json()
        reply = data["choices"][0]["message"]["content"]
        if not isinstance(reply, str) or not reply.strip():
            raise ProviderRequestError
        raw_usage = data.get("usage")
        usage = None
        if isinstance(raw_usage, dict):
            parsed = {}
            for source_key in ("prompt_tokens", "completion_tokens", "total_tokens"):
                value = raw_usage.get(source_key)
                if isinstance(value, int) and not isinstance(value, bool) and value >= 0:
                    parsed[source_key] = value
            if parsed:
                usage = parsed
        return reply.strip(), ModelWithUsage(selected_model, usage)
    except ProviderRequestError:
        raise
    except (httpx.HTTPError, KeyError, IndexError, TypeError, ValueError) as exc:
        raise ProviderRequestError from exc
