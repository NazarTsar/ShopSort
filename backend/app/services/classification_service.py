"""Прикладний сценарій класифікації. Не залежить від FastAPI і конкретної AI-бібліотеки.

Етапи: preprocessing.validate_text -> провайдер (AI) -> result_policy.interpret -> ClassificationResult.
"""
from __future__ import annotations

import asyncio
import logging
import math
import time

from app.domain.categories import CATEGORY_LABELS
from app.domain.errors import ProviderUnavailableError
from app.domain.interfaces import CategoryProvider, FieldExtractor
from app.domain.models import ClassificationResult, ProviderPrediction, ResultStatus
from app.services.preprocessing import MAX_LENGTH, MIN_LENGTH, validate_text  # noqa: F401 (реекспорт)
from app.services.result_policy import ResultPolicy, explain, interpret

logger = logging.getLogger("shopsort.service")


def _check_prediction(prediction: ProviderPrediction) -> None:
    """Відповідь провайдера має бути придатною: відомі категорії, ймовірності 0..1."""
    if not prediction.probabilities:
        raise ValueError("empty probabilities")
    for category, p in prediction.probabilities.items():
        if category not in CATEGORY_LABELS or not (0.0 <= p <= 1.0) or math.isnan(p):
            raise ValueError(f"invalid prediction item {category}={p}")


class ClassificationService:
    def __init__(
        self,
        provider: CategoryProvider,
        extractor: FieldExtractor,
        fallback: CategoryProvider | None = None,
        timeout_s: float = 2.0,
        policy: ResultPolicy | None = None,
    ):
        self.provider = provider
        self.extractor = extractor
        self.fallback = fallback
        self.timeout_s = timeout_s
        self.policy = policy or ResultPolicy()

    async def _call(self, provider: CategoryProvider, text: str) -> ProviderPrediction:
        prediction = await asyncio.wait_for(provider.predict(text), timeout=self.timeout_s)
        _check_prediction(prediction)
        return prediction

    async def predict(self, text: str) -> tuple[ProviderPrediction, str, bool]:
        """Повертає (прогноз, ім'я провайдера, чи це fallback)."""
        try:
            return await self._call(self.provider, text), self.provider.name, False
        except Exception as exc:  # noqa: BLE001 - будь-який збій основного провайдера
            logger.warning("Primary provider %s failed: %s", self.provider.name, type(exc).__name__)
            if self.fallback is None:
                raise ProviderUnavailableError("AI-компонент тимчасово недоступний, спробуйте пізніше") from exc
        try:
            return await self._call(self.fallback, text), self.fallback.name, True
        except Exception as exc:  # noqa: BLE001
            logger.error("Fallback provider %s failed: %s", self.fallback.name, type(exc).__name__)
            raise ProviderUnavailableError("AI-компонент тимчасово недоступний, спробуйте пізніше") from exc

    async def classify(self, raw_text: str) -> ClassificationResult:
        started = time.perf_counter()
        text = validate_text(raw_text)                                  # 1. підготовка даних
        prediction, provider_name, is_fallback = await self.predict(text)  # 2. AI
        status, alternatives = interpret(prediction, self.policy)       # 3. обробка результату

        category = label = confidence = None
        keywords: list[str] = []
        if status != ResultStatus.NO_RESULT:
            category = prediction.top_category
            label = CATEGORY_LABELS[category]
            confidence = round(prediction.probabilities[category], 3)
            keywords = prediction.keywords
        explanation = explain(status, label, keywords, alternatives)
        if is_fallback:
            explanation += " Відповідь резервного алгоритму (основна модель недоступна)."

        return ClassificationResult(
            status=status,
            category=category,
            category_label=label,
            confidence=confidence,
            alternatives=alternatives,
            keywords=keywords,
            explanation=explanation,
            extracted=self.extractor.extract(text),
            provider=provider_name,
            is_fallback=is_fallback,
            processing_ms=int((time.perf_counter() - started) * 1000),
        )
