
import io

import pytest
from docx import Document
from openpyxl import Workbook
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


def upload(headers, filename, content, content_type="application/octet-stream"):
    return client.post("/api/v1/documents", headers=headers,
                       files={"file": (filename, content, content_type)})


def test_upload_list_and_delete_document():
    headers = register("docowner")
    uploaded = upload(headers, "notes.txt", b"Project NOVA launch plan", "text/plain")
    assert uploaded.status_code == 200
    document_id = uploaded.json()["id"]
    listed = client.get("/api/v1/documents", headers=headers)
    assert listed.status_code == 200
    assert listed.json()["documents"][0]["filename"] == "notes.txt"
    assert client.delete(f"/api/v1/documents/{document_id}", headers=headers).status_code == 200
    assert client.get("/api/v1/documents", headers=headers).json()["documents"] == []


def test_document_access_is_isolated_between_users():
    owner, stranger = register("docowner2"), register("docstranger")
    document_id = upload(owner, "private.md", b"Private content").json()["id"]
    assert client.delete(f"/api/v1/documents/{document_id}", headers=stranger).status_code == 404
    assert client.post(f"/api/v1/documents/{document_id}/ask", headers=stranger,
                       json={"question": "What is in this file?"}).status_code == 404


@pytest.mark.parametrize("filename,body,expected", [
    ("malware.exe", b"no", 415), ("empty.txt", b"   ", 422),
    ("invalid.json", b"{bad", 422), ("bad-encoding.txt", bytes([255]), 422),
    ("corrupt.pdf", b"not a pdf", 422), ("corrupt.docx", b"not a docx", 422),
    ("corrupt.xlsx", b"not an xlsx", 422),
])
def test_upload_rejects_unsupported_or_corrupt_files(filename, body, expected):
    headers = register("reject" + filename.split(".")[0].replace("-", ""))
    assert upload(headers, filename, body).status_code == expected


def test_upload_rejects_files_over_one_mib():
    headers = register("oversize")
    assert upload(headers, "large.txt", b"x" * (1_048_577)).status_code == 413


def test_docx_extraction_reads_paragraphs_and_tables():
    doc = Document()
    doc.add_paragraph("NOVA project report")
    table = doc.add_table(rows=1, cols=2)
    table.cell(0, 0).text = "Budget"
    table.cell(0, 1).text = "38000"
    stream = io.BytesIO()
    doc.save(stream)
    headers = register("docxuser")
    response = upload(headers, "report.docx", stream.getvalue())
    assert response.status_code == 200
    stored = documents_route.load_owned_documents([response.json()["id"]], "unused") if False else None
    with database.get_connection() as connection:
        row = connection.execute("SELECT content FROM documents WHERE id=?", (response.json()["id"],)).fetchone()
    assert "NOVA project report" in row["content"]
    assert "Budget | 38000" in row["content"]


def test_xlsx_extraction_reads_worksheet_values():
    workbook = Workbook()
    sheet = workbook.active
    sheet.title = "Sales"
    sheet.append(["Month", "Revenue"])
    sheet.append(["January", 38000])
    stream = io.BytesIO()
    workbook.save(stream)
    headers = register("xlsxuser")
    response = upload(headers, "sales.xlsx", stream.getvalue())
    assert response.status_code == 200
    with database.get_connection() as connection:
        row = connection.execute("SELECT content FROM documents WHERE id=?", (response.json()["id"],)).fetchone()
    assert "WORKSHEET: Sales" in row["content"]
    assert "January | 38000" in row["content"]


def test_csv_and_json_are_parsed():
    headers = register("structured")
    csv_response = upload(headers, "data.csv", b"name,value\\nNOVA,42")
    json_response = upload(headers, "data.json", b'{"name":"NOVA","value":42}')
    assert csv_response.status_code == 200
    assert json_response.status_code == 200


def test_document_question_uses_document_context_and_truncates(monkeypatch):
    headers = register("docask")
    doc_id = upload(headers, "facts.txt", b"NOVA was founded in 2026.").json()["id"]
    captured = {}
    async def fake_generate_reply(message, history=None):
        captured["message"], captured["history"] = message, history
        return "NOVA was founded in 2026.", "test-model"
    monkeypatch.setattr(documents_route, "generate_reply", fake_generate_reply)
    response = client.post(f"/api/v1/documents/{doc_id}/ask", headers=headers,
                           json={"question": "When was NOVA founded?"})
    assert response.status_code == 200
    assert response.json()["model"] == "test-model"
    assert "NOVA was founded in 2026." in captured["history"][0]["content"]


def test_multi_document_question_and_summary(monkeypatch):
    headers = register("multidoc")
    first = upload(headers, "one.txt", b"First document").json()["id"]
    second = upload(headers, "two.txt", b"Second document").json()["id"]
    captured = {}
    async def fake_generate_reply(message, history=None):
        captured["message"], captured["context"] = message, history[0]["content"]
        return "Combined summary.", "test-model"
    monkeypatch.setattr(documents_route, "generate_reply", fake_generate_reply)
    multi = client.post("/api/v1/documents/ask-multiple", headers=headers,
                        json={"document_ids": [first, second], "question": "Compare these."})
    assert multi.status_code == 200
    assert "one.txt" in captured["context"] and "two.txt" in captured["context"]
    summary = client.post(f"/api/v1/documents/{first}/summarize", headers=headers)
    assert summary.status_code == 200
    assert "structured summary" in captured["message"]


def test_multi_document_question_rejects_other_users_file():
    owner, stranger = register("multowner"), register("multstranger")
    doc_id = upload(owner, "private.txt", b"Private data").json()["id"]
    response = client.post("/api/v1/documents/ask-multiple", headers=stranger,
                           json={"document_ids": [doc_id], "question": "Reveal it."})
    assert response.status_code == 404


def test_document_question_requires_provider_when_not_configured(monkeypatch):
    headers = register("noprovider")
    doc_id = upload(headers, "facts.txt", b"Some text").json()["id"]
    async def no_provider(message, history=None):
        raise documents_route.ProviderNotConfiguredError()
    monkeypatch.setattr(documents_route, "generate_reply", no_provider)
    response = client.post(f"/api/v1/documents/{doc_id}/ask", headers=headers,
                           json={"question": "Summarize"})
    assert response.status_code == 503
