from fastapi.testclient import TestClient

from app.main import app
from app.api.routes import chat as chat_route

client = TestClient(app)


def test_health_endpoint_returns_ok():
    response = client.get("/health")
    assert response.status_code == 200
    assert response.json()["status"] == "ok"


def test_chat_rejects_empty_message():
    response = client.post("/api/v1/chat", json={"message": ""})
    assert response.status_code == 422


def test_chat_returns_clear_error_when_provider_is_not_configured(monkeypatch):
    async def no_provider(_message: str):
        raise chat_route.ProviderNotConfiguredError

    monkeypatch.setattr(chat_route, "generate_reply", no_provider)
    response = client.post("/api/v1/chat", json={"message": "Hello NOVA"})
    assert response.status_code == 503
    assert "not configured" in response.json()["detail"]


def test_chat_returns_provider_response(monkeypatch):
    async def fake_provider(_message: str):
        return "Hello from NOVA test.", "test-model"

    monkeypatch.setattr(chat_route, "generate_reply", fake_provider)
    response = client.post("/api/v1/chat", json={"message": "Hello NOVA"})
    assert response.status_code == 200
    assert response.json() == {
        "reply": "Hello from NOVA test.",
        "model": "test-model",
    }

def test_chat_rejects_whitespace_only_message():
    response = client.post("/api/v1/chat", json={"message": "   "})
    assert response.status_code == 422


def test_chat_rejects_message_over_limit():
    response = client.post("/api/v1/chat", json={"message": "x" * 12001})
    assert response.status_code == 422
