from datetime import datetime, timezone\n\nfrom fastapi.testclient import TestClient

from app.main import app
from app.api.routes import conversations as conversations_route
from app.core import database

client = TestClient(app)


def register(username):
    response = client.post("/api/v1/auth/register", json={
        "username": username,
        "email": username + "@example.com",
        "password": "long-test-pass-123",
    })
    assert response.status_code == 200
    return {"Authorization": "Bearer " + response.json()["access_token"]}


def add_capped_plan(headers, username, token_limit, monkeypatch):
    from app.api.routes import subscriptions as subscriptions_route
    from types import SimpleNamespace

    user = client.get("/api/v1/auth/me", headers=headers).json()["user"]
    monkeypatch.setattr(subscriptions_route, "settings", SimpleNamespace(admin_user_ids=(user["id"],), admin_emails=()))
    plan = client.post("/api/v1/subscriptions/admin/plans", headers=headers, json={
        "name": "Capped " + username, "billing_period": "monthly", "token_limit": token_limit,
    })
    assert plan.status_code == 200
    target_headers = register(username + "_member")
    target = client.get("/api/v1/auth/me", headers=target_headers).json()["user"]
    assigned = client.post(f"/api/v1/subscriptions/admin/users/{target['id']}", headers=headers, json={
        "plan_id": plan.json()["id"], "status": "active", "duration_days": 30,
    })
    assert assigned.status_code == 200
    return target_headers, target["id"]


def test_capped_plan_blocks_chat_when_reported_tokens_reach_limit(tmp_path, monkeypatch):
    monkeypatch.setenv("NOVA_DATABASE_PATH", str(tmp_path / "quota.db"))
    database.initialize_database()
    admin = register("quota_admin")
    user_headers, user_id = add_capped_plan(admin, "quota", 100, monkeypatch)
    with database.get_connection() as connection:
        connection.execute(
            """INSERT INTO ai_usage
               (user_id,model_id,prompt_tokens,completion_tokens,total_tokens,usage_reported,created_at)
               VALUES (?,?,?,?,?,1,?)""",
            (user_id, "test-model", 60, 40, 100, datetime.now(timezone.utc).isoformat()),
        )
    async def should_not_run(_message, history=None):
        raise AssertionError("Provider must not be called after quota exhaustion.")
    monkeypatch.setattr(conversations_route, "generate_reply", should_not_run)
    conversation_id = client.post("/api/v1/conversations", headers=user_headers, json={}).json()["id"]
    response = client.post(
        f"/api/v1/conversations/{conversation_id}/messages",
        headers=user_headers, json={"message": "Hello"},
    )
    assert response.status_code == 429
    assert "token limit" in response.json()["detail"]


def test_capped_plan_blocks_when_prior_usage_cannot_be_metered(tmp_path, monkeypatch):
    monkeypatch.setenv("NOVA_DATABASE_PATH", str(tmp_path / "unmetered.db"))
    database.initialize_database()
    admin = register("unmetered_admin")
    user_headers, user_id = add_capped_plan(admin, "unmetered", 500, monkeypatch)
    with database.get_connection() as connection:
        connection.execute(
            """INSERT INTO ai_usage
               (user_id,model_id,total_tokens,usage_reported,created_at)
               VALUES (?, ?, NULL, 0, ?)""",
            (user_id, "unknown-model", datetime.now(timezone.utc).isoformat()),
        )
    async def should_not_run(_message, history=None):
        raise AssertionError("Provider must not be called when prior usage is unknown.")
    monkeypatch.setattr(conversations_route, "generate_reply", should_not_run)
    conversation_id = client.post("/api/v1/conversations", headers=user_headers, json={}).json()["id"]
    response = client.post(
        f"/api/v1/conversations/{conversation_id}/messages",
        headers=user_headers, json={"message": "Hello"},
    )
    assert response.status_code == 503
    assert "cannot verify token usage" in response.json()["detail"]


def test_capped_plan_returns_remaining_quota_after_metered_chat(tmp_path, monkeypatch):
    monkeypatch.setenv("NOVA_DATABASE_PATH", str(tmp_path / "remaining.db"))
    database.initialize_database()
    admin = register("remaining_admin")
    user_headers, _user_id = add_capped_plan(admin, "remaining", 100, monkeypatch)
    class MeteredModel(str):
        usage = {"prompt_tokens": 20, "completion_tokens": 10, "total_tokens": 30}
    async def fake_provider(_message, history=None):
        return "Quota-aware response", MeteredModel("test-model")
    monkeypatch.setattr(conversations_route, "generate_reply", fake_provider)
    conversation_id = client.post("/api/v1/conversations", headers=user_headers, json={}).json()["id"]
    response = client.post(
        f"/api/v1/conversations/{conversation_id}/messages",
        headers=user_headers, json={"message": "Hello"},
    )
    assert response.status_code == 200
    assert response.json()["quota"] == {
        "token_limit": 100, "tokens_used": 30, "tokens_remaining": 70,
    }
