"""Прикладний сценарій класифікації. Не залежить від FastAPI і конкретної AI-бібліотеки."""
from __future__ import annotations

import asyncio
import logging
import math
import time

from app.domain.categories import CATEGORY_LABELS
from app.domain.errors import InvalidInputError, ProviderUnavailableError
from app.domain.interfaces import CategoryProvider, FieldExtractor
from app.domain.models import ClassificationResult, ProviderPrediction

logger = logging.getLogger("shopsort.service")

MIN_LENGTH = 3
MAX_LENGTH = 500


def validate_text(raw: str) -> str:
    text = raw.strip()
    if len(text) < MIN_LENGTH or len(text) > MAX_LENGTH:
        raise InvalidInputError(f"Опис має містити від {MIN_LENGTH} до {MAX_LENGTH} символів")
    if not any(ch.isalpha() for ch in text):
        raise InvalidInputError("Опис має містити хоча б одну літеру")
    return text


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
    ):
        self.provider = provider
        self.extractor = extractor
        self.fallback = fallback
        self.timeout_s = timeout_s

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
        text = validate_text(raw_text)
        prediction, provider_name, is_fallback = await self.predict(text)

        category = prediction.top_category
        label = CATEGORY_LABELS[category]
        keywords = prediction.keywords
        explanation = (
            f"Категорію «{label}» визначено за словами: {', '.join(keywords)}."
            if keywords else f"Категорію «{label}» визначено за загальною схожістю опису."
        )
        if is_fallback:
            explanation += " Відповідь резервного алгоритму (основна модель недоступна)."

        return ClassificationResult(
            category=category,
            category_label=label,
            confidence=round(prediction.probabilities[category], 3),
            keywords=keywords,
            explanation=explanation,
            extracted=self.extractor.extract(text),
            provider=provider_name,
            is_fallback=is_fallback,
            processing_ms=int((time.perf_counter() - started) * 1000),
        )
