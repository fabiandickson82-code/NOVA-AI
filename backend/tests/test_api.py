import pytest
from fastapi.testclient import TestClient

from app.main import app
from app.api.routes import chat as chat_route
from app.api.routes import conversations as conversations_route
from app.core import database

client = TestClient(app)


@pytest.fixture(autouse=True)
def isolated_database(tmp_path, monkeypatch):
    monkeypatch.setenv("NOVA_DATABASE_PATH", str(tmp_path / "test-nova.db"))
    database.initialize_database()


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
    assert response.json() == {"reply": "Hello from NOVA test.", "model": "test-model"}


def test_chat_rejects_whitespace_only_message():
    response = client.post("/api/v1/chat", json={"message": "   "})
    assert response.status_code == 422


def test_chat_rejects_message_over_limit():
    response = client.post("/api/v1/chat", json={"message": "x" * 12001})
    assert response.status_code == 422


def test_conversation_create_list_and_retrieve():
    created = client.post("/api/v1/conversations", json={})
    assert created.status_code == 200
    conversation_id = created.json()["id"]
    listed = client.get("/api/v1/conversations")
    assert listed.status_code == 200
    assert listed.json()["conversations"][0]["id"] == conversation_id
    retrieved = client.get(f"/api/v1/conversations/{conversation_id}")
    assert retrieved.status_code == 200
    assert retrieved.json()["messages"] == []


def test_conversation_message_is_persisted(monkeypatch):
    async def fake_provider(_message: str, history=None):
        assert history == []
        return "Stored reply", "test-model"

    monkeypatch.setattr(conversations_route, "generate_reply", fake_provider)
    conversation_id = client.post("/api/v1/conversations", json={}).json()["id"]
    response = client.post(
        f"/api/v1/conversations/{conversation_id}/messages",
        json={"message": "Remember this thread"},
    )
    assert response.status_code == 200
    history = client.get(f"/api/v1/conversations/{conversation_id}").json()["messages"]
    assert [item["role"] for item in history] == ["user", "assistant"]
    assert history[1]["content"] == "Stored reply"


def test_unknown_conversation_returns_404():
    response = client.get("/api/v1/conversations/not-a-real-id")
    assert response.status_code == 404
