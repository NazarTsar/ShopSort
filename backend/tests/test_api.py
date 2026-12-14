from fastapi.testclient import TestClient

from app.main import app

client = TestClient(app)


def test_health():
    resp = client.get("/health")
    assert resp.status_code == 200
    assert resp.json()["status"] == "ok"


def test_classify_valid():
    resp = client.post("/api/v1/classify", json={"text": "Смартфон Samsung 128 ГБ, ціна 12999 грн"})
    assert resp.status_code == 200
    body = resp.json()
    assert body["category"] == "electronics"
    assert body["extracted"]["brand"] == "Samsung"
    assert body["extracted"]["price"] == 12999.0
    assert 0 <= body["confidence"] <= 1


def test_classify_empty_text():
    resp = client.post("/api/v1/classify", json={"text": "   "})
    assert resp.status_code == 422
    assert resp.json()["error_code"] == "validation_error"


def test_classify_missing_field():
    resp = client.post("/api/v1/classify", json={})
    assert resp.status_code == 422
    assert "обов'язковим" in resp.json()["message"]


def test_ai_failure_returns_controlled_503(monkeypatch):
    import app.main as main

    def boom(_text):
        raise RuntimeError("secret internal details")

    monkeypatch.setattr(main.classifier, "predict", boom)
    resp = client.post("/api/v1/classify", json={"text": "Смартфон Samsung"})
    assert resp.status_code == 503
    assert "secret" not in resp.text
    assert resp.json()["error_code"] == "http_error"


def test_classify_only_digits():
    resp = client.post("/api/v1/classify", json={"text": "12345"})
    assert resp.status_code == 422
