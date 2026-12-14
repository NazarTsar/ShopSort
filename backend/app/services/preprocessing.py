"""Етап 1: перевірка й підготовка вхідних даних (до виклику AI)."""
from __future__ import annotations

import re

from app.domain.errors import InvalidInputError

MIN_LENGTH = 3
MAX_LENGTH = 500
_SPACES = re.compile(r"\s+")


def validate_text(raw: str) -> str:
    text = _SPACES.sub(" ", raw).strip()
    if len(text) < MIN_LENGTH or len(text) > MAX_LENGTH:
        raise InvalidInputError(f"Опис має містити від {MIN_LENGTH} до {MAX_LENGTH} символів")
    if not any(ch.isalpha() for ch in text):
        raise InvalidInputError("Опис має містити хоча б одну літеру")
    return text
