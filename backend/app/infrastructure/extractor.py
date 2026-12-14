"""Правило-орієнтоване виділення полів з опису товару (ціна, бренд, обсяг/вага).

Це не AI, а детерміновані регулярні вирази: вони доповнюють класифікатор
і дають користувачу структуровані поля.
"""
from __future__ import annotations

import re

from app.domain.models import ExtractedFields

KNOWN_BRANDS = [
    "Samsung", "Xiaomi", "Apple", "Lenovo", "Sony", "JBL", "Asus", "TP-Link", "Logitech",
    "Zara", "H&M", "Reserved", "Levi's", "Mango", "Uniqlo", "Colin's",
    "Nike", "Adidas", "Puma", "New Balance", "Skechers", "Ecco", "Kari",
    "Галичина", "Яготинське", "Roshen", "Lavazza", "Ahmad Tea", "Хуторок", "Моршинська",
    "Ariel", "Persil", "Fairy", "Domestos", "Finish", "Lenor", "Mr Proper", "Cif",
    "L'Oreal", "Nivea", "Garnier", "Maybelline", "Dove", "La Roche-Posay", "Avon",
    "Tefal", "IKEA", "Gardena", "Ardesto", "Rondell", "Home Line", "Fiskars",
    "Decathlon", "Wilson", "Head", "Kelme", "Tramp", "Spokey", "Bergen",
    "LEGO", "Barbie", "Hasbro", "Pampers", "Huggies", "Chicco", "Hot Wheels",
    "Ранок", "Kite", "BIC", "Faber-Castell", "КСД",
]

_PRICE_RE = re.compile(
    r"(\d[\d\s]{0,9}(?:[.,]\d{1,2})?)\s*(грн|uah|₴|\$|usd|€|eur)(?![\w])", re.IGNORECASE
)
_AMOUNT_RE = re.compile(
    r"(\d+(?:[.,]\d+)?)\s*(кг|г|л|мл|гб|тб|шт|мАг|вт)(?![\w])", re.IGNORECASE
)
_CURRENCY = {"грн": "UAH", "uah": "UAH", "₴": "UAH", "$": "USD", "usd": "USD", "€": "EUR", "eur": "EUR"}


def extract_price(text: str) -> tuple[float | None, str | None]:
    match = _PRICE_RE.search(text)
    if not match:
        return None, None
    raw = match.group(1).replace(" ", "").replace(",", ".")
    try:
        return float(raw), _CURRENCY[match.group(2).lower()]
    except ValueError:
        return None, None


def extract_brand(text: str) -> str | None:
    lowered = text.lower()
    # Довші назви перевіряємо першими, щоб "New Balance" не перекрився коротшою.
    for brand in sorted(KNOWN_BRANDS, key=len, reverse=True):
        if re.search(rf"(?<![\w]){re.escape(brand.lower())}(?![\w])", lowered):
            return brand
    return None


def extract_amount(text: str) -> str | None:
    match = _AMOUNT_RE.search(text)
    if not match:
        return None
    return f"{match.group(1)} {match.group(2)}"


class RegexFieldExtractor:
    def extract(self, text: str) -> ExtractedFields:
        price, currency = extract_price(text)
        return ExtractedFields(price=price, currency=currency, brand=extract_brand(text), amount=extract_amount(text))
