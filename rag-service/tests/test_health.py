from fastapi.testclient import TestClient

from rag_service.main import app

client = TestClient(app)


def test_health_returns_ok():
    response = client.get("/health")
    assert response.status_code == 200
    assert response.json() == {"status": "ok"}


def test_version_returns_service_metadata():
    response = client.get("/version")
    assert response.status_code == 200
    body = response.json()
    assert body["service"] == "rag-service"
    assert body["version"]
