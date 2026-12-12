import pytest
from fastapi.testclient import TestClient

from app.main import app
from app.core import database
from app.api.routes import documents as documents_route

client = TestClient(app)


@pytest.fixture(autouse=True)
def isolated_database(tmp_path, monkeypatch):
    monkeypatch.setenv("NOVA_DATABASE_PATH", str(tmp_path / "documents.db"))
    database.initialize_database()


def register(username):
    response = client.post("/api/v1/auth/register", json={
        "username": username,
        "email": username + "@example.com",
        "password": "long-test-pass-123",
    })
    assert response.status_code == 200
    return {"Authorization": "Bearer " + response.json()["access_token"]}


def test_user_can_upload_list_and_delete_text_document():
    headers = register("docowner")
    uploaded = client.post(
        "/api/v1/documents",
        headers=headers,
        files={"file": ("notes.txt", b"Project NOVA launch plan", "text/plain")},
    )
    assert uploaded.status_code == 200
    document_id = uploaded.json()["id"]

    listed = client.get("/api/v1/documents", headers=headers)
    assert listed.status_code == 200
    assert listed.json()["documents"][0]["filename"] == "notes.txt"

    deleted = client.delete(f"/api/v1/documents/{document_id}", headers=headers)
    assert deleted.status_code == 200
    assert deleted.json()["deleted"] is True
    assert client.get("/api/v1/documents", headers=headers).json()["documents"] == []


def test_document_access_is_isolated_between_users():
    owner = register("docowner2")
    stranger = register("docstranger")
    uploaded = client.post(
        "/api/v1/documents",
        headers=owner,
        files={"file": ("private.md", b"Private content", "text/markdown")},
    )
    document_id = uploaded.json()["id"]
    assert client.delete(f"/api/v1/documents/{document_id}", headers=stranger).status_code == 404
    assert client.post(
        f"/api/v1/documents/{document_id}/ask",
        headers=stranger,
        json={"question": "What is in this file?"},
    ).status_code == 404


@pytest.mark.parametrize("filename,body,expected", [
    ("malware.exe", b"no", 415),
    ("empty.txt", b"   ", 422),
    ("invalid.json", b"{bad", 422),
    ("bad-encoding.txt", bytes([255]), 422),
])
def test_upload_rejects_unsupported_or_invalid_files(filename, body, expected):
    headers = register("reject" + filename.split(".")[0].replace("-", ""))
    response = client.post(
        "/api/v1/documents",
        headers=headers,
        files={"file": (filename, body, "application/octet-stream")},
    )
    assert response.status_code == expected


def test_document_question_uses_document_as_system_context(monkeypatch):
    headers = register("docask")
    uploaded = client.post(
        "/api/v1/documents",
        headers=headers,
        files={"file": ("facts.txt", b"NOVA was founded in 2026.", "text/plain")},
    )
    document_id = uploaded.json()["id"]
    captured = {}

    async def fake_generate_reply(message, history=None):
        captured["message"] = message
        captured["history"] = history
        return "The document says NOVA was founded in 2026.", "test-model"

    monkeypatch.setattr(documents_route, "generate_reply", fake_generate_reply)
    response = client.post(
        f"/api/v1/documents/{document_id}/ask",
        headers=headers,
        json={"question": "When was NOVA founded?"},
    )
    assert response.status_code == 200
    assert response.json()["model"] == "test-model"
    assert captured["message"] == "When was NOVA founded?"
    assert "NOVA was founded in 2026." in captured["history"][0]["content"]
