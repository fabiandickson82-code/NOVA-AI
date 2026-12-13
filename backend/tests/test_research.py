import pytest
from types import SimpleNamespace
from fastapi.testclient import TestClient

from app.main import app
from app.core import database
from app.api.routes import research as research_route

client = TestClient(app)


@pytest.fixture(autouse=True)
def isolated_database(tmp_path, monkeypatch):
    monkeypatch.setenv("NOVA_DATABASE_PATH", str(tmp_path / "research.db"))
    database.initialize_database()
    monkeypatch.setattr(research_route, "settings", SimpleNamespace(search_base_url="https://search.example"))


def register(username):
    response = client.post("/api/v1/auth/register", json={
        "username": username, "email": username + "@example.com",
        "password": "long-test-pass-123",
    })
    assert response.status_code == 200
    return {"Authorization": "Bearer " + response.json()["access_token"]}


class FakeResponse:
    def raise_for_status(self):
        return None

    def json(self):
        return {"results": [
            {"title": "NOVA source", "url": "https://example.com/nova", "content": "A source snippet", "engine": "test"},
            {"title": "Bad URL", "url": "javascript:alert(1)", "content": "ignored"},
        ]}


class FakeClient:
    def __init__(self, *args, **kwargs):
        pass

    async def __aenter__(self):
        return self

    async def __aexit__(self, *args):
        return False

    async def get(self, *args, **kwargs):
        return FakeResponse()


def test_research_search_persists_results_and_history(monkeypatch):
    monkeypatch.setattr(research_route.httpx, "AsyncClient", FakeClient)
    headers = register("researcher")
    response = client.post("/api/v1/research/search", headers=headers,
                           json={"query": "NOVA AI project", "limit": 5})
    assert response.status_code == 200
    data = response.json()
    assert data["result_count"] == 1
    assert data["results"][0]["title"] == "NOVA source"
    history = client.get("/api/v1/research/history", headers=headers)
    assert history.status_code == 200
    assert history.json()["research"][0]["id"] == data["id"]
    assert client.get("/api/v1/research/" + data["id"], headers=headers).json()["query"] == "NOVA AI project"


def test_research_records_are_private():
    owner, stranger = register("researchowner"), register("researchguest")
    with database.get_connection() as connection:
        connection.execute(
            "INSERT INTO research_sessions (id,user_id,query,results_json,created_at) VALUES (?,?,?,?,?)",
            ("private-research", "missing-user", "secret query", "[]", "2026-01-01"),
        ) if False else None
    monkeypatch_data = {"id": "private-research"}
    with database.get_connection() as connection:
        user = connection.execute("SELECT id FROM users WHERE username='researchowner'").fetchone()
        connection.execute(
            "INSERT INTO research_sessions (id,user_id,query,results_json,created_at) VALUES (?,?,?,?,?)",
            ("private-research", user["id"], "secret query", "[]", "2026-01-01"),
        )
    assert client.get("/api/v1/research/private-research", headers=stranger).status_code == 404
    assert client.delete("/api/v1/research/private-research", headers=stranger).status_code == 404
    assert client.get("/api/v1/research/private-research", headers=owner).status_code == 200


def test_search_requires_configuration(monkeypatch):
    monkeypatch.setattr(research_route, "settings", SimpleNamespace(search_base_url=""))
    headers = register("nosearch")
    response = client.post("/api/v1/research/search", headers=headers,
                           json={"query": "research topic"})
    assert response.status_code == 503


def test_research_summarization_requires_ai_provider(monkeypatch):
    headers = register("researchsummary")
    with database.get_connection() as connection:
        user = connection.execute("SELECT id FROM users WHERE username='researchsummary'").fetchone()
        connection.execute(
            "INSERT INTO research_sessions (id,user_id,query,results_json,created_at) VALUES (?,?,?,?,?)",
            ("summary-record", user["id"], "test query", '[{"title":"Source","url":"https://example.com","snippet":"Text"}]', "2026-01-01"),
        )
    async def no_provider(*args, **kwargs):
        raise research_route.ProviderNotConfiguredError()
    monkeypatch.setattr(research_route, "generate_reply", no_provider)
    response = client.post("/api/v1/research/summary-record/summarize", headers=headers)
    assert response.status_code == 503
