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


def register_user(username="tester", email=None):
    email = email or f"{username}@example.com"
    response = client.post("/api/v1/auth/register", json={"username": username, "email": email, "password": "long-test-pass-123"})
    assert response.status_code == 200
    return {"Authorization": "Bearer " + response.json()["access_token"]}


def test_health_endpoint_returns_ok():
    response = client.get("/health")
    assert response.status_code == 200
    assert response.json()["status"] == "ok"


def test_chat_rejects_empty_message():
    response = client.post("/api/v1/chat", headers=register_user("chat_empty"), json={"message": ""})
    assert response.status_code == 422


def test_chat_returns_clear_error_when_provider_is_not_configured(monkeypatch):
    async def no_provider(_message: str):
        raise chat_route.ProviderNotConfiguredError
    monkeypatch.setattr(chat_route, "generate_reply", no_provider)
    response = client.post("/api/v1/chat", headers=register_user("chat_no_provider"), json={"message": "Hello NOVA"})
    assert response.status_code == 503
    assert "not configured" in response.json()["detail"]


def test_chat_returns_provider_response(monkeypatch):
    async def fake_provider(_message: str):
        return "Hello from NOVA test.", "test-model"
    monkeypatch.setattr(chat_route, "generate_reply", fake_provider)
    response = client.post("/api/v1/chat", headers=register_user("chat_provider"), json={"message": "Hello NOVA"})
    assert response.status_code == 200
    assert response.json() == {"reply": "Hello from NOVA test.", "model": "test-model"}


def test_chat_rejects_whitespace_only_message():
    assert client.post("/api/v1/chat", headers=register_user("chat_whitespace"), json={"message": "   "}).status_code == 422


def test_chat_rejects_message_over_limit():
    assert client.post("/api/v1/chat", headers=register_user("chat_long"), json={"message": "x" * 12001}).status_code == 422


def test_auth_register_login_me_and_logout():
    registered = client.post("/api/v1/auth/register", json={"username": "alice", "email": "alice@example.com", "password": "strong-pass-123"})
    assert registered.status_code == 200
    token = registered.json()["access_token"]
    headers = {"Authorization": "Bearer " + token}
    assert client.get("/api/v1/auth/me", headers=headers).json()["user"]["username"] == "alice"
    logged_out = client.post("/api/v1/auth/logout", headers=headers)
    assert logged_out.status_code == 200
    assert client.get("/api/v1/auth/me", headers=headers).status_code == 401
    login = client.post("/api/v1/auth/login", json={"username": "alice", "password": "strong-pass-123"})
    assert login.status_code == 200


def test_auth_rejects_duplicate_username_and_weak_password():
    payload = {"username": "alice", "email": "alice@example.com", "password": "strong-pass-123"}
    assert client.post("/api/v1/auth/register", json=payload).status_code == 200
    assert client.post("/api/v1/auth/register", json=payload).status_code == 409
    assert client.post("/api/v1/auth/register", json={"username": "bob", "email": "bob@example.com", "password": "short"}).status_code == 422


def test_conversations_require_authentication():
    assert client.get("/api/v1/conversations").status_code == 401
    assert client.post("/api/v1/conversations", json={}).status_code == 401


def test_conversation_create_list_and_retrieve():
    headers = register_user()
    created = client.post("/api/v1/conversations", json={}, headers=headers)
    assert created.status_code == 200
    conversation_id = created.json()["id"]
    listed = client.get("/api/v1/conversations", headers=headers)
    assert listed.status_code == 200
    assert listed.json()["conversations"][0]["id"] == conversation_id
    retrieved = client.get(f"/api/v1/conversations/{conversation_id}", headers=headers)
    assert retrieved.status_code == 200
    assert retrieved.json()["messages"] == []


def test_conversation_message_is_persisted(monkeypatch):
    async def fake_provider(_message: str, history=None):
        assert history == []
        return "Stored reply", "test-model"
    monkeypatch.setattr(conversations_route, "generate_reply", fake_provider)
    headers = register_user()
    conversation_id = client.post("/api/v1/conversations", json={}, headers=headers).json()["id"]
    response = client.post(
        f"/api/v1/conversations/{conversation_id}/messages",
        json={"message": "Remember this thread"},
        headers=headers,
    )
    assert response.status_code == 200
    history = client.get(f"/api/v1/conversations/{conversation_id}", headers=headers).json()["messages"]
    assert [item["role"] for item in history] == ["user", "assistant"]
    assert history[1]["content"] == "Stored reply"


def test_users_cannot_access_each_others_conversations():
    alice = register_user("alice")
    bob = register_user("bobby")
    conversation_id = client.post("/api/v1/conversations", json={}, headers=alice).json()["id"]
    assert client.get(f"/api/v1/conversations/{conversation_id}", headers=bob).status_code == 404
    assert client.post(f"/api/v1/conversations/{conversation_id}/messages", json={"message": "steal"}, headers=bob).status_code == 404
    assert client.get("/api/v1/conversations", headers=bob).json()["conversations"] == []


def test_unknown_conversation_returns_404():
    headers = register_user()
    assert client.get("/api/v1/conversations/not-a-real-id", headers=headers).status_code == 404


def test_provider_status_does_not_expose_secrets(monkeypatch):
    from types import SimpleNamespace
    from app.api.routes import system as system_route

    monkeypatch.setattr(system_route, "settings", SimpleNamespace(ai_base_url="https://provider.example/v1", ai_api_key="super-secret-key", ai_model="nova-test-model"))
    response = client.get("/api/v1/system/provider-status")
    assert response.status_code == 200
    assert response.json() == {
        "configured": True,
        "provider": "OpenAI-compatible",
        "model": "nova-test-model",
        "message": "AI provider endpoint and model are configured.",
    }
    assert "super-secret-key" not in response.text


def test_provider_status_reports_missing_configuration(monkeypatch):
    from types import SimpleNamespace
    from app.api.routes import system as system_route

    monkeypatch.setattr(system_route, "settings", SimpleNamespace(ai_base_url="", ai_api_key="", ai_model=""))
    response = client.get("/api/v1/system/provider-status")
    assert response.status_code == 200
    assert response.json()["configured"] is False
    assert response.json()["model"] is None


def test_admin_endpoint_rejects_regular_users():
    headers = register_user("ordinary")
    response = client.get("/api/v1/admin/overview", headers=headers)
    assert response.status_code == 403


def test_admin_endpoint_returns_platform_metrics_and_users(monkeypatch):
    from types import SimpleNamespace
    from app.api.routes import admin as admin_route

    headers = register_user("owner")
    current = client.get("/api/v1/auth/me", headers=headers).json()["user"]
    monkeypatch.setattr(admin_route, "settings", SimpleNamespace(admin_user_ids=(current["id"],), admin_emails=()))
    response = client.get("/api/v1/admin/overview", headers=headers)
    assert response.status_code == 200
    assert response.json()["metrics"]["users"] == 1
    assert response.json()["users"][0]["username"] == "owner"


def test_configured_admin_emails_receive_admin_access(monkeypatch):
    from types import SimpleNamespace
    from app.api.routes import admin as admin_route
    from app.api.routes import auth as auth_route
    email = "dicksonfabian14@gmail.com"
    headers = register_user("dickson", email)
    configured = (email, "fabiandickson14@gmail.com", "fabiandickson82@gmail.com")
    monkeypatch.setattr(auth_route, "settings", SimpleNamespace(admin_user_ids=(), admin_emails=configured))
    monkeypatch.setattr(admin_route, "settings", SimpleNamespace(admin_user_ids=(), admin_emails=configured))
    assert client.get("/api/v1/auth/me", headers=headers).json()["user"]["is_admin"] is True
    assert client.get("/api/v1/admin/overview", headers=headers).status_code == 200


def test_login_accepts_email_address():
    client.post("/api/v1/auth/register", json={"username": "mailuser", "email": "mailuser@example.com", "password": "strong-pass-123"})
    response = client.post("/api/v1/auth/login", json={"username": "mailuser@example.com", "password": "strong-pass-123"})
    assert response.status_code == 200


def test_admin_can_suspend_and_reactivate_regular_user(monkeypatch):
    from types import SimpleNamespace
    from app.api.routes import admin as admin_route

    admin_headers = register_user("owner", "owner@example.com")
    admin_user = client.get("/api/v1/auth/me", headers=admin_headers).json()["user"]
    monkeypatch.setattr(admin_route, "settings", SimpleNamespace(admin_user_ids=(admin_user["id"],), admin_emails=()))
    user_headers = register_user("member", "member@example.com")
    member = client.get("/api/v1/auth/me", headers=user_headers).json()["user"]

    suspended = client.patch(f"/api/v1/admin/users/{member['id']}/status", json={"is_active": False}, headers=admin_headers)
    assert suspended.status_code == 200
    assert suspended.json()["is_active"] is False
    assert client.get("/api/v1/auth/me", headers=user_headers).status_code == 401
    login = client.post("/api/v1/auth/login", json={"username": "member", "password": "long-test-pass-123"})
    assert login.status_code == 403

    reactivated = client.patch(f"/api/v1/admin/users/{member['id']}/status", json={"is_active": True}, headers=admin_headers)
    assert reactivated.status_code == 200
    assert client.post("/api/v1/auth/login", json={"username": "member", "password": "long-test-pass-123"}).status_code == 200


def test_admin_cannot_suspend_self_or_another_admin(monkeypatch):
    from types import SimpleNamespace
    from app.api.routes import admin as admin_route

    admin_headers = register_user("owner", "owner@example.com")
    admin_user = client.get("/api/v1/auth/me", headers=admin_headers).json()["user"]
    monkeypatch.setattr(admin_route, "settings", SimpleNamespace(admin_user_ids=(admin_user["id"],), admin_emails=()))
    assert client.patch(f"/api/v1/admin/users/{admin_user['id']}/status", json={"is_active": False}, headers=admin_headers).status_code == 400

    second_admin = register_user("secondadmin", "second@example.com")
    second = client.get("/api/v1/auth/me", headers=second_admin).json()["user"]
    monkeypatch.setattr(admin_route, "settings", SimpleNamespace(admin_user_ids=(admin_user["id"], second["id"]), admin_emails=()))
    assert client.patch(f"/api/v1/admin/users/{second['id']}/status", json={"is_active": False}, headers=admin_headers).status_code == 403


def test_admin_account_changes_are_recorded_in_audit_log(monkeypatch):
    from types import SimpleNamespace
    from app.api.routes import admin as admin_route

    admin_headers = register_user("auditowner", "auditowner@example.com")
    admin_user = client.get("/api/v1/auth/me", headers=admin_headers).json()["user"]
    monkeypatch.setattr(admin_route, "settings", SimpleNamespace(admin_user_ids=(admin_user["id"],), admin_emails=()))
    member_headers = register_user("auditmember", "auditmember@example.com")
    member = client.get("/api/v1/auth/me", headers=member_headers).json()["user"]

    changed = client.patch(f"/api/v1/admin/users/{member['id']}/status", json={"is_active": False}, headers=admin_headers)
    assert changed.status_code == 200
    audit = client.get("/api/v1/admin/audit", headers=admin_headers)
    assert audit.status_code == 200
    assert audit.json()["events"][0]["action"] == "user_suspended"
    assert audit.json()["events"][0]["admin_username"] == "auditowner"
    assert audit.json()["events"][0]["target_username"] == "auditmember"


def test_openai_compatible_provider_sends_model_and_context(monkeypatch):
    import httpx
    from types import SimpleNamespace
    from app.providers import openai_compatible as provider

    monkeypatch.setattr(provider, "settings", SimpleNamespace(
        ai_base_url="https://api.example/v1/",
        ai_api_key="private-test-key",
        ai_model="nova-model",
    ))
    captured = {}

    def handler(request):
        captured["url"] = str(request.url)
        captured["authorization"] = request.headers["Authorization"]
        captured["payload"] = __import__("json").loads(request.content)
        return httpx.Response(200, json={"choices": [{"message": {"content": "  NOVA response  "}}]})

    import asyncio
    reply, model = asyncio.run(provider.generate_reply(
        "New question",
        [{"role": "user", "content": "Earlier question"}, {"role": "assistant", "content": "Earlier answer"}],
        transport=httpx.MockTransport(handler),
    ))
    assert reply == "NOVA response"
    assert model == "nova-model"
    assert captured["url"] == "https://api.example/v1/chat/completions"
    assert captured["authorization"] == "Bearer private-test-key"
    assert captured["payload"]["model"] == "nova-model"
    assert captured["payload"]["messages"][-1] == {"role": "user", "content": "New question"}
    assert len(captured["payload"]["messages"]) == 3


def test_openai_compatible_provider_rejects_missing_configuration(monkeypatch):
    from types import SimpleNamespace
    from app.providers import openai_compatible as provider

    monkeypatch.setattr(provider, "settings", SimpleNamespace(ai_base_url="", ai_api_key="", ai_model=""))
    import asyncio
    with pytest.raises(provider.ProviderNotConfiguredError):
        asyncio.run(provider.generate_reply("Hello"))


def test_openai_compatible_provider_sanitizes_http_errors(monkeypatch):
    import httpx
    from types import SimpleNamespace
    from app.providers import openai_compatible as provider

    monkeypatch.setattr(provider, "settings", SimpleNamespace(
        ai_base_url="https://api.example/v1",
        ai_api_key="private-test-key",
        ai_model="nova-model",
    ))

    def handler(_request):
        return httpx.Response(401, json={"error": {"message": "invalid secret"}})

    import asyncio
    with pytest.raises(provider.ProviderRequestError):
        asyncio.run(provider.generate_reply("Hello", transport=httpx.MockTransport(handler)))


def test_openai_compatible_provider_rejects_empty_model_reply(monkeypatch):
    import httpx
    from types import SimpleNamespace
    from app.providers import openai_compatible as provider

    monkeypatch.setattr(provider, "settings", SimpleNamespace(
        ai_base_url="https://api.example/v1",
        ai_api_key="private-test-key",
        ai_model="nova-model",
    ))

    def handler(_request):
        return httpx.Response(200, json={"choices": [{"message": {"content": " "}}]})

    import asyncio
    with pytest.raises(provider.ProviderRequestError):
        asyncio.run(provider.generate_reply("Hello", transport=httpx.MockTransport(handler)))


def test_local_openai_compatible_provider_does_not_require_api_key(monkeypatch):
    import asyncio
    import httpx
    from types import SimpleNamespace
    from app.providers import openai_compatible as provider

    monkeypatch.setattr(provider, "settings", SimpleNamespace(
        ai_base_url="http://127.0.0.1:11434/v1",
        ai_api_key="",
        ai_model="llama3.2",
    ))
    captured = {}

    def handler(request):
        captured["authorization"] = request.headers.get("Authorization")
        return httpx.Response(200, json={"choices": [{"message": {"content": "Local NOVA reply"}}]})

    reply, model = asyncio.run(provider.generate_reply(
        "Hello",
        transport=httpx.MockTransport(handler),
    ))
    assert reply == "Local NOVA reply"
    assert model == "llama3.2"
    assert captured["authorization"] is None


def test_admin_can_register_activate_and_delete_ai_models(monkeypatch):
    from types import SimpleNamespace
    from app.api.routes import admin as admin_route

    headers = register_user("modeladmin", "modeladmin@example.com")
    current = client.get("/api/v1/auth/me", headers=headers).json()["user"]
    monkeypatch.setattr(admin_route, "settings", SimpleNamespace(admin_user_ids=(current["id"],), admin_emails=()))

    created = client.post("/api/v1/admin/models", json={"name": "Llama Local", "model_id": "llama3.2"}, headers=headers)
    assert created.status_code == 200
    model_id = created.json()["id"]
    assert client.get("/api/v1/admin/models", headers=headers).json()["models"][0]["model_id"] == "llama3.2"

    activated = client.patch(f"/api/v1/admin/models/{model_id}/activate", headers=headers)
    assert activated.status_code == 200
    assert activated.json()["is_active"] is True
    assert client.get("/api/v1/admin/models", headers=headers).json()["models"][0]["is_active"] is True

    blocked_delete = client.delete(f"/api/v1/admin/models/{model_id}", headers=headers)
    assert blocked_delete.status_code == 409

    second = client.post("/api/v1/admin/models", json={"name": "Small Llama", "model_id": "llama3.2:1b"}, headers=headers)
    assert second.status_code == 200
    assert client.patch(f"/api/v1/admin/models/{second.json()['id']}/activate", headers=headers).status_code == 200
    deleted = client.delete(f"/api/v1/admin/models/{model_id}", headers=headers)
    assert deleted.status_code == 200
    assert len(client.get("/api/v1/admin/models", headers=headers).json()["models"]) == 1


def test_regular_user_cannot_manage_ai_models():
    headers = register_user("modelmember")
    assert client.get("/api/v1/admin/models", headers=headers).status_code == 403
    assert client.post("/api/v1/admin/models", json={"name": "No", "model_id": "nope"}, headers=headers).status_code == 403


def test_provider_uses_admin_selected_model(monkeypatch):
    import asyncio
    import httpx
    from types import SimpleNamespace
    from app.core.database import get_connection
    from app.providers import openai_compatible as provider

    monkeypatch.setattr(provider, "settings", SimpleNamespace(
        ai_base_url="http://127.0.0.1:11434/v1",
        ai_api_key="",
        ai_model="environment-default",
    ))
    with get_connection() as connection:
        connection.execute(
            "INSERT INTO ai_models (id, name, model_id, is_active, created_at) VALUES (?, ?, ?, 1, ?)",
            ("selected-model", "Selected model", "llama3.2:1b", "2026-12-12T00:00:00+00:00"),
        )
    captured = {}

    def handler(request):
        import json
        captured["model"] = json.loads(request.content)["model"]
        return httpx.Response(200, json={"choices": [{"message": {"content": "selected"}}]})

    reply, model = asyncio.run(provider.generate_reply("Hi", transport=httpx.MockTransport(handler)))
    assert reply == "selected"
    assert model == "llama3.2:1b"
    assert captured["model"] == "llama3.2:1b"



def test_usage_ledger_records_successful_chat_and_is_private(monkeypatch):
    async def fake_provider(_message: str, history=None):
        return "Usage test reply", "usage-test-model"
    monkeypatch.setattr(conversations_route, "generate_reply", fake_provider)
    alice = register_user("usagealice")
    bob = register_user("usagebob")
    conversation_id = client.post("/api/v1/conversations", json={}, headers=alice).json()["id"]
    response = client.post(
        f"/api/v1/conversations/{conversation_id}/messages",
        json={"message": "Track this request"}, headers=alice,
    )
    assert response.status_code == 200
    own = client.get("/api/v1/usage/me", headers=alice)
    assert own.status_code == 200
    assert own.json()["usage"]["requests"] == 1
    assert own.json()["usage"]["total_tokens"] == 0
    assert own.json()["metering_status"] == "awaiting_provider_token_metadata"
    other = client.get("/api/v1/usage/me", headers=bob)
    assert other.status_code == 200
    assert other.json()["usage"]["requests"] == 0


def test_admin_usage_endpoint_requires_admin_and_aggregates(monkeypatch):
    from types import SimpleNamespace
    from app.api.routes import admin as admin_route
    headers = register_user("usageadmin")
    current = client.get("/api/v1/auth/me", headers=headers).json()["user"]
    monkeypatch.setattr(admin_route, "settings", SimpleNamespace(admin_user_ids=(current["id"],), admin_emails=()))
    member = register_user("usage_member")
    conversation_id = client.post("/api/v1/conversations", json={}, headers=member).json()["id"]
    async def fake_provider(_message: str, history=None):
        return "Logged", "meter-test-model"
    monkeypatch.setattr(conversations_route, "generate_reply", fake_provider)
    client.post(f"/api/v1/conversations/{conversation_id}/messages", json={"message":"hello"}, headers=member)
    summary = client.get("/api/v1/admin/usage/summary", headers=headers)
    assert summary.status_code == 200
    assert summary.json()["summary"]["requests"] == 1
    assert any(row["username"] == "usage_member" and row["requests"] == 1 for row in summary.json()["users"])
    assert client.get("/api/v1/admin/usage/summary", headers=member).status_code == 403



def test_usage_metering_status_reflects_actual_provider_metadata():
    headers = register_user("meterstatus")
    initial = client.get("/api/v1/usage/me", headers=headers)
    assert initial.status_code == 200
    assert initial.json()["metering_status"] == "no_usage_yet"
    assert initial.json()["usage"]["metered_requests"] == 0

    user = client.get("/api/v1/auth/me", headers=headers).json()["user"]
    with database.get_connection() as connection:
        connection.execute(
            """INSERT INTO ai_usage
               (user_id, model_id, prompt_tokens, completion_tokens, total_tokens,
                usage_reported, estimated_cost, created_at)
               VALUES (?, ?, ?, ?, ?, 1, ?, ?)""",
            (user["id"], "metered-model", 12, 8, 20, 0.0, "2026-12-13T00:00:00+00:00"),
        )
    metered = client.get("/api/v1/usage/me", headers=headers)
    assert metered.status_code == 200
    assert metered.json()["metering_status"] == "provider_token_metadata_available"
    assert metered.json()["usage"]["metered_requests"] == 1
    assert metered.json()["usage"]["total_tokens"] == 20


def test_usage_metering_status_reports_partial_metering():
    headers = register_user("partialmeter")
    user = client.get("/api/v1/auth/me", headers=headers).json()["user"]
    with database.get_connection() as connection:
        connection.executemany(
            """INSERT INTO ai_usage
               (user_id, model_id, prompt_tokens, completion_tokens, total_tokens,
                usage_reported, estimated_cost, created_at)
               VALUES (?, ?, ?, ?, ?, ?, ?, ?)""",
            [
                (user["id"], "metered-model", 10, 5, 15, 1, 0.0, "2026-12-13T00:00:00+00:00"),
                (user["id"], "unmetered-model", None, None, None, 0, None, "2026-12-13T00:01:00+00:00"),
            ],
        )
    response = client.get("/api/v1/usage/me", headers=headers)
    assert response.status_code == 200
    assert response.json()["metering_status"] == "partially_metered"
    assert response.json()["usage"]["requests"] == 2
    assert response.json()["usage"]["metered_requests"] == 1
