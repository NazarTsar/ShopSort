"""Mock / fallback provider: детерміновані правила за ключовими основами слів.

Використовується:
- у тестах як MockProvider (без scikit-learn і без навчання моделі);
- як резервний провайдер, коли основна модель недоступна (SHOPSORT_FALLBACK_ENABLED=true).
"""
from __future__ import annotations

import re

from app.domain.categories import CATEGORY_LABELS
from app.domain.models import ProviderPrediction

KEYWORD_STEMS: dict[str, list[str]] = {
    "electronics": ["смартфон", "телефон", "ноутбук", "навушник", "планшет", "телевізор", "монітор", "роутер",
                    "павербанк", "зарядн", "клавіатур", "мишк", "usb", "bluetooth", "гб", "samsung", "xiaomi", "apple"],
    "clothing": ["футболк", "куртк", "джинс", "сукн", "светр", "худі", "сорочк", "пальто", "штан", "спідниц",
                 "піджак", "шорти", "пуховик", "кардиган"],
    "footwear": ["кросівк", "черевик", "туфл", "кеди", "чобот", "сандал", "капці", "мокасин", "лофер", "взутт"],
    "groceries": ["молок", "хліб", "сир", "кава", "чай", "гречк", "рис", "макарон", "олі", "шоколад", "яйц",
                  "йогурт", "борошн", "цукор", "печив", "сік", "вода"],
    "household": ["прання", "пральн", "посуд", "відбілювач", "чищення", "кондиціонер для білизни", "освіжувач",
                  "накип", "мийн", "domestos", "fairy", "persil", "ariel"],
    "beauty": ["шампун", "крем", "туш", "помад", "парфум", "дезодорант", "сироватк", "лак для нігт", "бальзам",
               "гель для душу", "маск", "spf"],
    "home": ["сковорід", "сковород", "каструл", "ковдр", "подушк", "постільн", "ламп", "горщик", "шланг", "рушник",
             "штор", "ножі", "килим", "сушарк", "лопат"],
    "sports": ["гантел", "йог", "велосипед", "м'яч", "намет", "спальн", "ракетк", "скакалк", "туристичн", "фітнес",
               "ковзан", "лижі", "турнік", "термос"],
    "toys": ["конструктор", "ляльк", "іграшк", "пазл", "настільна гра", "коляск", "підгузк", "дитяч", "lego"],
    "books": ["книг", "роман", "підручник", "зошит", "щоденник", "ручк", "олівц", "блокнот", "енциклопед",
              "комікс", "словник", "маркер"],
}

_WORD_RE = re.compile(r"[\w'’-]+", re.UNICODE)


class KeywordProvider:
    name = "keyword-rules"

    def __init__(self, stems: dict[str, list[str]] | None = None):
        self.stems = stems or KEYWORD_STEMS

    async def predict(self, text: str) -> ProviderPrediction:
        return self.predict_sync(text)

    def predict_sync(self, text: str) -> ProviderPrediction:
        lowered = text.lower()
        words = _WORD_RE.findall(lowered)
        scores: dict[str, float] = {}
        matched: dict[str, list[str]] = {}
        for category in CATEGORY_LABELS:
            hits = [w for w in words if any(w.startswith(s) for s in self.stems.get(category, []))]
            hits += [s for s in self.stems.get(category, []) if " " in s and s in lowered]
            matched[category] = list(dict.fromkeys(hits))
            scores[category] = float(len(matched[category]))
        # Згладжування: категорія без збігів отримує малу, але ненульову ймовірність.
        total = sum(scores.values()) + 0.1 * len(scores)
        probabilities = {c: (s + 0.1) / total for c, s in scores.items()}
        top = max(probabilities, key=probabilities.get)
        return ProviderPrediction(probabilities, matched[top][:3], in_vocabulary=any(scores.values()))
