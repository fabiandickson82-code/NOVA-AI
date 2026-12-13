import asyncio
from types import SimpleNamespace

import httpx

from app.providers import openai_compatible as provider


def test_provider_exposes_authoritative_usage(monkeypatch):
    monkeypatch.setattr(provider, "settings", SimpleNamespace(
        ai_base_url="https://meter.example/v1",
        ai_api_key="",
        ai_model="meter-model",
    ))

    def handler(_request):
        return httpx.Response(200, json={
            "choices": [{"message": {"content": "metered response"}}],
            "usage": {
                "prompt_tokens": 21,
                "completion_tokens": 9,
                "total_tokens": 30,
            },
        })

    reply, model = asyncio.run(provider.generate_reply(
        "hello", transport=httpx.MockTransport(handler)
    ))
    assert reply == "metered response"
    assert model == "meter-model"
    assert model.usage == {
        "prompt_tokens": 21,
        "completion_tokens": 9,
        "total_tokens": 30,
    }
