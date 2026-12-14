"""Pydantic-схеми HTTP API (окремо від доменних моделей)."""
from __future__ import annotations

from pydantic import BaseModel, Field, field_validator

from app.domain.errors import InvalidInputError
from app.domain.models import ClassificationResult
from app.services.classification_service import validate_text


class ClassifyRequest(BaseModel):
    text: str = Field(..., description="Опис товару", examples=["Смартфон Samsung 128 ГБ, ціна 12999 грн"])

    @field_validator("text")
    @classmethod
    def validate(cls, value: str) -> str:
        try:
            return validate_text(value)
        except InvalidInputError as exc:
            raise ValueError(exc.message) from exc


class ExtractedFieldsSchema(BaseModel):
    price: float | None = None
    currency: str | None = None
    brand: str | None = None
    amount: str | None = None


class ClassifyResponse(BaseModel):
    category: str
    category_label: str
    confidence: float
    keywords: list[str]
    explanation: str
    extracted: ExtractedFieldsSchema
    provider: str
    is_fallback: bool
    processing_ms: int

    @classmethod
    def from_domain(cls, r: ClassificationResult) -> "ClassifyResponse":
        return cls(
            category=r.category,
            category_label=r.category_label,
            confidence=r.confidence,
            keywords=r.keywords,
            explanation=r.explanation,
            extracted=ExtractedFieldsSchema(**vars(r.extracted)),
            provider=r.provider,
            is_fallback=r.is_fallback,
            processing_ms=r.processing_ms,
        )


class CategoryInfo(BaseModel):
    code: str
    label: str
    examples: list[str]


class ErrorResponse(BaseModel):
    error_code: str
    message: str
