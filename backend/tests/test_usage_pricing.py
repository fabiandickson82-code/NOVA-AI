import pytest
from fastapi.testclient import TestClient

from app.main import app
from app.api.routes import conversations as conversations_route
from app.core import database
from app.providers.openai_compatible import ModelWithUsage

client = TestClient(app)


@pytest.fixture(autouse=True)
def isolated_database(tmp_path, monkeypatch):
    monkeypatch.setenv("NOVA_DATABASE_PATH", str(tmp_path / "pricing-test.db"))
    database.initialize_database()


def register(username):
    response = client.post("/api/v1/auth/register", json={
        "username": username,
        "email": username + "@example.com",
        "password": "long-test-pass-123",
    })
    assert response.status_code == 200
    return {"Authorization": "Bearer " + response.json()["access_token"]}


def test_admin_pricing_controls_and_cost_calculation(monkeypatch):
    from types import SimpleNamespace
    from app.api.routes import admin as admin_route

    admin_headers = register("pricingadmin")
    admin_user = client.get("/api/v1/auth/me", headers=admin_headers).json()["user"]
    monkeypatch.setattr(admin_route, "settings", SimpleNamespace(
        admin_user_ids=(admin_user["id"],), admin_emails=()
    ))

    saved = client.put(
        "/api/v1/admin/pricing/demo-model",
        json={"input_cost_per_1m": 1000, "output_cost_per_1m": 2000},
        headers=admin_headers,
    )
    assert saved.status_code == 200
    assert saved.json()["currency"] == "TZS"
    assert client.get("/api/v1/admin/pricing", headers=admin_headers).json()["pricing"][0]["model_id"] == "demo-model"

    user_headers = register("pricinguser")
    async def metered_provider(_message, history=None):
        return "metered", ModelWithUsage("demo-model", {
            "prompt_tokens": 1000,
            "completion_tokens": 500,
            "total_tokens": 1500,
        })
    monkeypatch.setattr(conversations_route, "generate_reply", metered_provider)

    conversation_id = client.post("/api/v1/conversations", json={}, headers=user_headers).json()["id"]
    sent = client.post(
        f"/api/v1/conversations/{conversation_id}/messages",
        json={"message": "calculate"},
        headers=user_headers,
    )
    assert sent.status_code == 200
    usage = client.get("/api/v1/usage/me", headers=user_headers).json()["usage"]
    assert usage["total_tokens"] == 1500
    assert usage["estimated_cost"] == pytest.approx(2.0)


def test_regular_user_cannot_change_model_pricing():
    headers = register("notpricingadmin")
    response = client.put(
        "/api/v1/admin/pricing/demo-model",
        json={"input_cost_per_1m": 1, "output_cost_per_1m": 1},
        headers=headers,
    )
    assert response.status_code == 403
