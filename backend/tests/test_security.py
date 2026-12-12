from fastapi.testclient import TestClient

from app.main import app, _failed_login_attempts
from app.core import database
from app.api.routes import auth as auth_route

client = TestClient(app)


def test_security_headers_are_added(tmp_path, monkeypatch):
    monkeypatch.setenv("NOVA_DATABASE_PATH", str(tmp_path / "security.db"))
    database.initialize_database()
    _failed_login_attempts.clear()
    response = client.get("/health")
    assert response.status_code == 200
    assert response.headers["x-content-type-options"] == "nosniff"
    assert response.headers["x-frame-options"] == "DENY"
    assert response.headers["referrer-policy"] == "strict-origin-when-cross-origin"
    assert "microphone=(self)" in response.headers["permissions-policy"]


def test_login_throttles_repeated_failed_attempts(tmp_path, monkeypatch):
    monkeypatch.setenv("NOVA_DATABASE_PATH", str(tmp_path / "login-limit.db"))
    database.initialize_database()
    _failed_login_attempts.clear()
    monkeypatch.setattr(auth_route, "verify_password", lambda password, stored: False)
    client.post("/api/v1/auth/register", json={
        "username": "security-user", "email": "security@example.com",
        "password": "strong-security-password",
    })
    payload = {"username": "security-user", "password": "wrong-password-123"}
    for _ in range(10):
        assert client.post("/api/v1/auth/login", json=payload).status_code == 401
    limited = client.post("/api/v1/auth/login", json=payload)
    assert limited.status_code == 429
    assert limited.headers["retry-after"] == "60"
