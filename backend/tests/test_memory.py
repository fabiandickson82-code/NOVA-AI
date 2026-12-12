import pytest
from fastapi.testclient import TestClient

from app.main import app
from app.core import database
from app.api.routes import conversations as conversations_route
from app.api.routes.memory import get_memory_context

client = TestClient(app)


@pytest.fixture(autouse=True)
def isolated_database(tmp_path, monkeypatch):
    monkeypatch.setenv("NOVA_DATABASE_PATH", str(tmp_path / "memory.db"))
    database.initialize_database()


def register(username):
    response = client.post("/api/v1/auth/register", json={
        "username": username, "email": username + "@example.com",
        "password": "long-test-pass-123",
    })
    assert response.status_code == 200
    return {"Authorization": "Bearer " + response.json()["access_token"]}


def test_memory_create_list_search_update_pin_and_delete():
    headers = register("memoryowner")
    created = client.post("/api/v1/memory", headers=headers, json={
        "title": "NOVA project", "content": "Build a premium AI workspace.",
        "category": "project", "tags": ["NOVA", "AI"],
    })
    assert created.status_code == 200
    memory_id = created.json()["id"]
    assert created.json()["tags"] == ["nova", "ai"]

    listed = client.get("/api/v1/memory", headers=headers)
    assert listed.status_code == 200 and len(listed.json()["memories"]) == 1
    searched = client.get("/api/v1/memory?q=premium&category=project", headers=headers)
    assert len(searched.json()["memories"]) == 1

    pinned = client.patch(f"/api/v1/memory/{memory_id}/pin?pinned=true", headers=headers)
    assert pinned.status_code == 200 and pinned.json()["is_pinned"] is True

    updated = client.put(f"/api/v1/memory/{memory_id}", headers=headers, json={
        "title": "NOVA roadmap", "content": "Continue building features.",
        "category": "project", "tags": ["roadmap"],
    })
    assert updated.status_code == 200
    assert client.get(f"/api/v1/memory/{memory_id}", headers=headers).json()["title"] == "NOVA roadmap"
    assert client.delete(f"/api/v1/memory/{memory_id}", headers=headers).status_code == 200
    assert client.get(f"/api/v1/memory/{memory_id}", headers=headers).status_code == 404


def test_memories_are_private_to_the_owner():
    owner, stranger = register("memoryprivate"), register("memoryguest")
    memory_id = client.post("/api/v1/memory", headers=owner, json={
        "title": "Private note", "content": "Only the owner can read this.",
    }).json()["id"]
    assert client.get(f"/api/v1/memory/{memory_id}", headers=stranger).status_code == 404
    assert client.put(f"/api/v1/memory/{memory_id}", headers=stranger, json={
        "title": "Changed", "content": "No access",
    }).status_code == 404
    assert client.delete(f"/api/v1/memory/{memory_id}", headers=stranger).status_code == 404
    assert client.get("/api/v1/memory", headers=stranger).json()["memories"] == []


def test_memory_context_is_limited_and_only_contains_owner_memories():
    headers = register("memorycontext")
    client.post("/api/v1/memory", headers=headers, json={
        "title": "Preferred style", "content": "Use concise Swahili responses.",
        "category": "preference", "tags": ["language"],
    })
    with database.get_connection() as connection:
        user = connection.execute("SELECT id FROM users WHERE username='memorycontext'").fetchone()
        assert "Use concise Swahili responses." in get_memory_context(user["id"])
        assert get_memory_context("some-other-user") == ""


def test_chat_includes_saved_memory_context(monkeypatch):
    headers = register("memorychat")
    client.post("/api/v1/memory", headers=headers, json={
        "title": "Response preference", "content": "Answer in Kiswahili.",
        "category": "preference",
    })
    conversation = client.post("/api/v1/conversations", headers=headers, json={})
    conversation_id = conversation.json()["id"]
    captured = {}

    async def fake_generate_reply(message, history=None):
        captured["history"] = history
        return "Habari!", "test-model"

    monkeypatch.setattr(conversations_route, "generate_reply", fake_generate_reply)
    response = client.post(
        f"/api/v1/conversations/{conversation_id}/messages",
        headers=headers, json={"message": "Hello"},
    )
    assert response.status_code == 200
    assert captured["history"][0]["role"] == "system"
    assert "Answer in Kiswahili." in captured["history"][0]["content"]


def test_memory_requires_auth_and_rejects_blank_fields():
    assert client.get("/api/v1/memory").status_code == 401
    headers = register("memoryvalidation")
    response = client.post("/api/v1/memory", headers=headers, json={
        "title": "  ", "content": "content",
    })
    assert response.status_code == 422


def test_memory_tag_limit_is_enforced():
    headers = register("memorytags")
    response = client.post("/api/v1/memory", headers=headers, json={
        "title": "Tags", "content": "Test", "tags": [f"tag{i}" for i in range(11)],
    })
    assert response.status_code == 422
