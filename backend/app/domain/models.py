"""Доменні моделі: не залежать від FastAPI, Pydantic і scikit-learn."""
from __future__ import annotations

from dataclasses import dataclass, field


@dataclass(frozen=True)
class ExtractedFields:
    price: float | None = None
    currency: str | None = None
    brand: str | None = None
    amount: str | None = None


@dataclass(frozen=True)
class ProviderPrediction:
    """Сира відповідь AI-провайдера: ймовірності класів і слова-пояснення."""
    probabilities: dict[str, float]
    keywords: list[str] = field(default_factory=list)

    @property
    def top_category(self) -> str:
        return max(self.probabilities, key=self.probabilities.get)


@dataclass(frozen=True)
class ClassificationResult:
    category: str
    category_label: str
    confidence: float
    keywords: list[str]
    explanation: str
    extracted: ExtractedFields
    provider: str
    is_fallback: bool
    processing_ms: int
