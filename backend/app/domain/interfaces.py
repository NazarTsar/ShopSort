"""Контракти зовнішніх залежностей прикладного сервісу."""
from __future__ import annotations

from typing import Protocol

from app.domain.models import ExtractedFields, ProviderPrediction


class CategoryProvider(Protocol):
    """AI-провайдер категорій. Реалізації: SklearnProvider (real), KeywordProvider (mock/fallback)."""

    name: str

    async def predict(self, text: str) -> ProviderPrediction:
        """Повертає ймовірності категорій. Будь-який збій -> виняток (сервіс його обробляє)."""
        ...


class FieldExtractor(Protocol):
    def extract(self, text: str) -> ExtractedFields: ...
