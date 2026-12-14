"""Тести прикладного сервісу БЕЗ реальної моделі: лише mock/fake провайдери."""
import asyncio

import pytest

from app.domain.errors import InvalidInputError, ProviderUnavailableError
from app.domain.models import ProviderPrediction
from app.infrastructure.extractor import RegexFieldExtractor
from app.infrastructure.providers.failing_provider import FailingProvider
from app.infrastructure.providers.keyword_provider import KeywordProvider
from app.services.classification_service import ClassificationService


class StubProvider:
    """Fake з фіксованою відповіддю."""
    name = "stub"

    def __init__(self, probabilities, keywords=None, delay=0.0):
        self.probabilities = probabilities
        self.keywords = keywords or []
        self.delay = delay
        self.calls = 0

    async def predict(self, text):
        self.calls += 1
        if self.delay:
            await asyncio.sleep(self.delay)
        return ProviderPrediction(self.probabilities, self.keywords)


def run(coro):
    return asyncio.run(coro)


def make(provider, fallback=None, timeout_s=1.0):
    return ClassificationService(provider, RegexFieldExtractor(), fallback=fallback, timeout_s=timeout_s)


def test_success_with_stub_provider_builds_result():
    service = make(StubProvider({"footwear": 0.8, "clothing": 0.2}, ["кросівки"]))
    result = run(service.classify("  Кросівки Nike 3499 грн  "))
    assert result.category == "footwear"
    assert result.category_label == "Взуття"
    assert result.confidence == 0.8
    assert "кросівки" in result.explanation
    assert result.extracted.brand == "Nike" and result.extracted.price == 3499.0
    assert result.provider == "stub" and result.is_fallback is False


def test_invalid_input_never_reaches_provider():
    stub = StubProvider({"books": 1.0})
    with pytest.raises(InvalidInputError):
        run(make(stub).classify("123"))
    assert stub.calls == 0


def test_provider_failure_without_fallback_is_domain_error():
    with pytest.raises(ProviderUnavailableError) as exc:
        run(make(FailingProvider()).classify("Смартфон Samsung"))
    assert "Simulated" not in exc.value.message


def test_invalid_provider_response_is_rejected():
    """Провайдер повернув невідому категорію -> контрольована помилка, а не 500."""
    with pytest.raises(ProviderUnavailableError):
        run(make(StubProvider({"weapons": 1.0})).classify("Щось дивне"))


def test_mock_keyword_provider_is_interchangeable():
    result = run(make(KeywordProvider()).classify("Шкіряні черевики, розмір 43"))
    assert result.category == "footwear"
    assert result.provider == "keyword-rules"


# --- розширення лаби 5: fallback provider ---

def test_fallback_used_when_primary_fails():
    result = run(make(FailingProvider(), fallback=KeywordProvider()).classify("Гантелі 2 x 5 кг"))
    assert result.category == "sports"
    assert result.is_fallback is True
    assert "резервного" in result.explanation


def test_fallback_used_on_primary_timeout():
    slow = StubProvider({"books": 1.0}, delay=0.5)
    result = run(make(slow, fallback=KeywordProvider(), timeout_s=0.05).classify("Зошит у клітинку"))
    assert result.is_fallback is True
    assert result.category == "books"


def test_both_providers_fail():
    with pytest.raises(ProviderUnavailableError):
        run(make(FailingProvider(), fallback=FailingProvider()).classify("Зошит у клітинку"))
