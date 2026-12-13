import pytest
from fastapi.testclient import TestClient
from types import SimpleNamespace

from app.main import app
from app.core import database
from app.api.routes import subscriptions as subscriptions_route

client = TestClient(app)


@pytest.fixture(autouse=True)
def isolated_database(tmp_path, monkeypatch):
    monkeypatch.setenv("NOVA_DATABASE_PATH", str(tmp_path / "subscriptions.db"))
    database.initialize_database()


def register(username):
    response = client.post("/api/v1/auth/register", json={
        "username": username,
        "email": username + "@example.com",
        "password": "long-test-pass-123",
    })
    assert response.status_code == 200
    return {"Authorization": "Bearer " + response.json()["access_token"]}


def make_admin(monkeypatch, headers):
    user = client.get("/api/v1/auth/me", headers=headers).json()["user"]
    monkeypatch.setattr(subscriptions_route, "settings", SimpleNamespace(
        admin_user_ids=(user["id"],), admin_emails=()
    ))
    return user


def test_admin_can_create_plan_and_assign_subscription(monkeypatch):
    admin_headers = register("subadmin")
    make_admin(monkeypatch, admin_headers)
    created = client.post("/api/v1/subscriptions/admin/plans", headers=admin_headers, json={
        "name": "NOVA Starter", "description": "Starter access", "price_tzs": None,
        "billing_period": "monthly", "token_limit": None,
    })
    assert created.status_code == 200
    plan = created.json()
    assert plan["price_tzs"] is None
    assert plan["is_active"] is True

    user_headers = register("subuser")
    user = client.get("/api/v1/auth/me", headers=user_headers).json()["user"]
    assigned = client.post(f"/api/v1/subscriptions/admin/users/{user['id']}", headers=admin_headers, json={
        "plan_id": plan["id"], "status": "active", "duration_days": 30,
        "payment_reference": None,
    })
    assert assigned.status_code == 200
    assert assigned.json()["status"] == "active"
    current = client.get("/api/v1/subscriptions/me", headers=user_headers)
    assert current.status_code == 200
    assert current.json()["subscription"]["plan_name"] == "NOVA Starter"
    assert current.json()["subscription"]["status"] == "active"


def test_non_admin_cannot_manage_plans():
    headers = register("regularsubuser")
    response = client.post("/api/v1/subscriptions/admin/plans", headers=headers, json={
        "name": "Blocked", "billing_period": "monthly",
    })
    assert response.status_code == 403


def test_deactivated_plan_is_not_listed_or_assignable(monkeypatch):
    admin_headers = register("planadmin")
    make_admin(monkeypatch, admin_headers)
    plan = client.post("/api/v1/subscriptions/admin/plans", headers=admin_headers, json={
        "name": "Hidden Plan", "billing_period": "monthly",
    }).json()
    disabled = client.patch(
        f"/api/v1/subscriptions/admin/plans/{plan['id']}/status?is_active=false",
        headers=admin_headers,
    )
    assert disabled.status_code == 200
    assert client.get("/api/v1/subscriptions/plans", headers=admin_headers).json()["plans"] == []
    user = client.get("/api/v1/auth/me", headers=register("anotheruser")).json()["user"]
    rejected = client.post(f"/api/v1/subscriptions/admin/users/{user['id']}", headers=admin_headers, json={
        "plan_id": plan["id"], "status": "active",
    })
    assert rejected.status_code == 422


def test_expired_active_subscription_is_marked_expired_on_user_read(monkeypatch):
    admin_headers = register("expiryadmin")
    make_admin(monkeypatch, admin_headers)
    plan = client.post("/api/v1/subscriptions/admin/plans", headers=admin_headers, json={
        "name": "Time Limited", "billing_period": "monthly",
    }).json()
    user_headers = register("expiryuser")
    user = client.get("/api/v1/auth/me", headers=user_headers).json()["user"]
    assigned = client.post(f"/api/v1/subscriptions/admin/users/{user['id']}", headers=admin_headers, json={
        "plan_id": plan["id"], "status": "active", "duration_days": 30,
    })
    assert assigned.status_code == 200
    with database.get_connection() as connection:
        connection.execute(
            "UPDATE user_subscriptions SET ends_at=? WHERE id=?",
            ("2000-01-01T00:00:00+00:00", assigned.json()["id"]),
        )
    current = client.get("/api/v1/subscriptions/me", headers=user_headers)
    assert current.status_code == 200
    assert current.json()["subscription"]["status"] == "expired"


def test_admin_subscription_list_expires_due_active_subscriptions(monkeypatch):
    admin_headers = register("expirylistadmin")
    make_admin(monkeypatch, admin_headers)
    plan = client.post("/api/v1/subscriptions/admin/plans", headers=admin_headers, json={
        "name": "Expiring Plan", "billing_period": "monthly",
    }).json()
    user_headers = register("expirylistuser")
    user = client.get("/api/v1/auth/me", headers=user_headers).json()["user"]
    assigned = client.post(f"/api/v1/subscriptions/admin/users/{user['id']}", headers=admin_headers, json={
        "plan_id": plan["id"], "status": "active", "duration_days": 30,
    }).json()
    with database.get_connection() as connection:
        connection.execute(
            "UPDATE user_subscriptions SET ends_at=? WHERE id=?",
            ("2000-01-01T00:00:00+00:00", assigned["id"]),
        )
    listed = client.get("/api/v1/subscriptions/admin/users", headers=admin_headers)
    assert listed.status_code == 200
    item = next(row for row in listed.json()["subscriptions"] if row["id"] == assigned["id"])
    assert item["status"] == "expired"
