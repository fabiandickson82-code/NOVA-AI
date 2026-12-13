import base64
from types import SimpleNamespace

import httpx
import pytest
from fastapi.testclient import TestClient

from app.main import app
from app.core import database
from app.api.routes import images as image_route

client = TestClient(app)


@pytest.fixture(autouse=True)
def isolated_database(tmp_path, monkeypatch):
    monkeypatch.setenv("NOVA_DATABASE_PATH", str(tmp_path / "images.db"))
    database.initialize_database()


def register():
    response = client.post("/api/v1/auth/register", json={
        "username": "imageuser", "email": "imageuser@example.com",
        "password": "strong-image-pass-123",
    })
    return {"Authorization": "Bearer " + response.json()["access_token"]}


def test_image_generation_requires_authentication():
    assert client.post("/api/v1/images/generations", json={"prompt": "A violet star"}).status_code == 401


def test_image_generation_requires_provider(monkeypatch):
    monkeypatch.setattr(image_route, "settings", SimpleNamespace(image_base_url="", image_api_key="", image_model=""))
    response = client.post("/api/v1/images/generations", json={"prompt": "A violet star"}, headers=register())
    assert response.status_code == 503


def test_image_generation_uses_server_key_and_returns_bounded_png(monkeypatch):
    png = b"\x89PNG\r\n\x1a\nNOVA"
    captured = {}
    monkeypatch.setattr(image_route, "settings", SimpleNamespace(
        image_base_url="https://images.example/v1", image_api_key="server-secret", image_model="test-image-model"
    ))

    class FakeResponse:
        def raise_for_status(self):
            return None
        def json(self):
            return {"data": [{"b64_json": base64.b64encode(png).decode("ascii")}]}

    class FakeClient:
        def __init__(self, *args, **kwargs):
            pass
        async def __aenter__(self):
            return self
        async def __aexit__(self, *args):
            return False
        async def post(self, url, headers, json):
            captured.update(url=url, authorization=headers.get("Authorization"), payload=json)
            return FakeResponse()

    monkeypatch.setattr(image_route.httpx, "AsyncClient", FakeClient)
    response = client.post("/api/v1/images/generations", json={"prompt": "A violet star"}, headers=register())
    assert response.status_code == 200
    assert base64.b64decode(response.json()["image_base64"]) == png
    assert captured["authorization"] == "Bearer server-secret"
    assert captured["url"] == "https://images.example/v1/images/generations"
    assert captured["payload"]["model"] == "test-image-model"


def test_image_generation_rejects_invalid_provider_payload(monkeypatch):
    monkeypatch.setattr(image_route, "settings", SimpleNamespace(
        image_base_url="https://images.example/v1", image_api_key="", image_model="test-image-model"
    ))
    class FakeResponse:
        def raise_for_status(self):
            return None
        def json(self):
            return {"data": [{"b64_json": "not-valid-base64!"}]}
    class FakeClient:
        def __init__(self, *args, **kwargs):
            pass
        async def __aenter__(self):
            return self
        async def __aexit__(self, *args):
            return False
        async def post(self, *args, **kwargs):
            return FakeResponse()
    monkeypatch.setattr(image_route.httpx, "AsyncClient", FakeClient)
    response = client.post("/api/v1/images/generations", json={"prompt": "A violet star"}, headers=register())
    assert response.status_code == 502
