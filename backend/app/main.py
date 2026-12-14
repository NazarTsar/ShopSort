"""ShopSort backend (MVP, лабораторна робота 2)."""
from __future__ import annotations

import logging
import os
import time
from pathlib import Path

from fastapi import FastAPI, HTTPException, Request
from fastapi.exceptions import RequestValidationError
from fastapi.responses import JSONResponse
from pydantic import BaseModel, Field, field_validator

from app.categories import CATEGORY_EXAMPLES, CATEGORY_LABELS
from app.classifier import ProductClassifier
from app.extractor import extract_fields

logger = logging.getLogger("shopsort")

DATASET_PATH = os.getenv("SHOPSORT_DATASET", str(Path(__file__).resolve().parent.parent / "data" / "products.csv"))
FORCE_AI_ERROR = os.getenv("SHOPSORT_FORCE_AI_ERROR", "false").lower() == "true"

app = FastAPI(title="ShopSort API", version="0.2.0")
classifier = ProductClassifier(DATASET_PATH)


class ClassifyRequest(BaseModel):
    text: str = Field(..., description="Опис товару", examples=["Смартфон Samsung 128 ГБ, ціна 12999 грн"])

    @field_validator("text")
    @classmethod
    def validate_text(cls, value: str) -> str:
        value = value.strip()
        if len(value) < 3 or len(value) > 500:
            raise ValueError("Опис має містити від 3 до 500 символів")
        if not any(ch.isalpha() for ch in value):
            raise ValueError("Опис має містити хоча б одну літеру")
        return value


class ExtractedFields(BaseModel):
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
    extracted: ExtractedFields
    processing_ms: int


class CategoryInfo(BaseModel):
    code: str
    label: str
    examples: list[str]


@app.exception_handler(RequestValidationError)
async def validation_handler(_: Request, exc: RequestValidationError) -> JSONResponse:
    first = exc.errors()[0] if exc.errors() else {}
    message = str(first.get("msg", "Некоректний запит")).removeprefix("Value error, ")
    if first.get("type") == "missing":
        message = "Поле text є обов'язковим"
    return JSONResponse(status_code=422, content={"error_code": "validation_error", "message": message})


@app.exception_handler(HTTPException)
async def http_handler(_: Request, exc: HTTPException) -> JSONResponse:
    return JSONResponse(status_code=exc.status_code, content={"error_code": "http_error", "message": str(exc.detail)})


@app.get("/health")
def health() -> dict:
    return {"status": "ok", "model": "tfidf-logreg", "classes": len(classifier.classes)}


@app.get("/api/v1/categories", response_model=list[CategoryInfo])
def categories() -> list[CategoryInfo]:
    return [
        CategoryInfo(code=code, label=label, examples=CATEGORY_EXAMPLES.get(code, []))
        for code, label in CATEGORY_LABELS.items()
    ]


@app.post("/api/v1/classify", response_model=ClassifyResponse)
def classify(request: ClassifyRequest) -> ClassifyResponse:
    started = time.perf_counter()
    try:
        if FORCE_AI_ERROR:
            raise RuntimeError("forced AI failure")
        category, confidence, keywords = classifier.predict(request.text)
    except Exception:  # noqa: BLE001 - деталі лише в лог, клієнту контрольоване повідомлення
        logger.exception("AI component failed")
        raise HTTPException(status_code=503, detail="AI-компонент тимчасово недоступний, спробуйте пізніше")

    label = CATEGORY_LABELS.get(category, category)
    explanation = (
        f"Категорію «{label}» визначено за словами: {', '.join(keywords)}."
        if keywords else f"Категорію «{label}» визначено за загальною схожістю опису."
    )
    return ClassifyResponse(
        category=category,
        category_label=label,
        confidence=round(confidence, 3),
        keywords=keywords,
        explanation=explanation,
        extracted=ExtractedFields(**extract_fields(request.text)),
        processing_ms=int((time.perf_counter() - started) * 1000),
    )
