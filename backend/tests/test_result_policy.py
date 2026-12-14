"""Лаба 6: обробка невпевненого результату і відсутності придатного результату."""
import asyncio

from fastapi.testclient import TestClient

from app.domain.models import ProviderPrediction, ResultStatus
from app.infrastructure.extractor import RegexFieldExtractor
from app.main import app
from app.services.classification_service import ClassificationService
from app.services.result_policy import ResultPolicy, interpret

client = TestClient(app)
POLICY = ResultPolicy(uncertain_threshold=0.5, no_result_threshold=0.15)


def pred(probs, in_vocab=True):
    return ProviderPrediction(probs, [], in_vocab)


def test_confident_prediction_is_ok():
    status, alts = interpret(pred({"books": 0.8, "toys": 0.2}), POLICY)
    assert status == ResultStatus.OK and alts == []


def test_low_confidence_gives_top3_alternatives_sorted():
    probs = {"home": 0.4, "sports": 0.3, "toys": 0.2, "books": 0.06, "beauty": 0.04}
    status, alts = interpret(pred(probs), POLICY)
    assert status == ResultStatus.UNCERTAIN
    assert [a.category for a in alts] == ["home", "sports", "toys"]


def test_out_of_vocabulary_is_no_result_even_with_high_probability():
    status, _ = interpret(pred({"electronics": 0.9, "books": 0.1}, in_vocab=False), POLICY)
    assert status == ResultStatus.NO_RESULT


def test_very_low_confidence_is_no_result():
    status, _ = interpret(pred({c: 0.1 for c in ["home", "toys", "books", "beauty", "sports"]}), POLICY)
    assert status == ResultStatus.NO_RESULT


def test_disabled_policy_reproduces_baseline():
    status, _ = interpret(pred({"home": 0.2, "toys": 0.1}, in_vocab=False), ResultPolicy(enabled=False))
    assert status == ResultStatus.OK


class _Stub:
    name = "stub"

    def __init__(self, prediction):
        self.prediction = prediction

    async def predict(self, text):
        return self.prediction


def test_service_no_result_has_no_category():
    service = ClassificationService(_Stub(pred({"books": 0.9}, in_vocab=False)), RegexFieldExtractor())
    result = asyncio.run(service.classify("asdfgh qwerty"))
    assert result.status == "no_result"
    assert result.category is None and result.confidence is None
    assert "Не вдалося визначити" in result.explanation


def test_api_gibberish_returns_no_result():
    body = client.post("/api/v1/classify", json={"text": "asdfgh qwerty"}).json()
    assert body["status"] == "no_result" and body["category"] is None


def test_api_ambiguous_returns_alternatives_with_expected_category():
    body = client.post("/api/v1/classify", json={"text": "Ноутбук для навчання"}).json()
    assert body["status"] == "uncertain"
    assert "electronics" in [a["category"] for a in body["alternatives"]]


def test_api_regression_typical_still_ok():
    body = client.post("/api/v1/classify", json={"text": "Гантелі розбірні 20 кг"}).json()
    assert body["status"] == "ok" and body["category"] == "sports"


def test_stopwords_not_used_as_explanation():
    body = client.post("/api/v1/classify", json={"text": "Порошок для прання 4.5 кг"}).json()
    assert "для" not in body["keywords"]
