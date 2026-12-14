"""Regression-тести HTTP API з реальною моделлю (поведінка з лаби 2 має зберегтися)."""
from fastapi.testclient import TestClient

from app.api.dependencies import get_service
from app.infrastructure.extractor import RegexFieldExtractor
from app.infrastructure.providers.failing_provider import FailingProvider
from app.main import app
from app.services.classification_service import ClassificationService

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
    assert body["is_fallback"] is False


def test_classify_empty_text():
    resp = client.post("/api/v1/classify", json={"text": "   "})
    assert resp.status_code == 422
    assert resp.json()["error_code"] == "validation_error"


def test_classify_missing_field():
    resp = client.post("/api/v1/classify", json={})
    assert resp.status_code == 422
    assert "обов'язковим" in resp.json()["message"]


def test_ai_failure_returns_controlled_503():
    app.dependency_overrides[get_service] = lambda: ClassificationService(FailingProvider(), RegexFieldExtractor())
    try:
        resp = client.post("/api/v1/classify", json={"text": "Смартфон Samsung"})
    finally:
        app.dependency_overrides.clear()
    assert resp.status_code == 503
    assert resp.json()["error_code"] == "ai_unavailable"
    assert "Simulated" not in resp.text and "Traceback" not in resp.text


def test_classify_only_digits():
    resp = client.post("/api/v1/classify", json={"text": "12345"})
    assert resp.status_code == 422


def test_inflected_known_word_is_not_rejected():
    """Регресія дефекту лаби 6: «Велосипедний» (у датасеті лише «Велосипед») не має давати no_result."""
    resp = client.post("/api/v1/classify", json={"text": "Велосипедний шолом"})
    assert resp.status_code == 200
    assert resp.json()["status"] != "no_result"
