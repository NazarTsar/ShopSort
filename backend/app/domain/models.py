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
    # False, якщо в описі немає жодного слова, відомого провайдеру (лаба 6).
    in_vocabulary: bool = True

    @property
    def top_category(self) -> str:
        return max(self.probabilities, key=self.probabilities.get)

    def ranked(self) -> list[tuple[str, float]]:
        return sorted(self.probabilities.items(), key=lambda kv: kv[1], reverse=True)


class ResultStatus:
    OK = "ok"                # впевнений результат
    UNCERTAIN = "uncertain"  # модель не впевнена: є альтернативи, рішення за користувачем
    NO_RESULT = "no_result"  # придатного результату немає (незнайомі слова / дуже низька ймовірність)


@dataclass(frozen=True)
class Alternative:
    category: str
    category_label: str
    confidence: float


@dataclass(frozen=True)
class ClassificationResult:
    status: str
    category: str | None
    category_label: str | None
    confidence: float | None
    alternatives: list[Alternative]
    keywords: list[str]
    explanation: str
    extracted: ExtractedFields
    provider: str
    is_fallback: bool
    processing_ms: int
