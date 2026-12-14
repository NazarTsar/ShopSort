"""Етап 3: обробка результату AI (лаба 6, варіант А).

Перетворює сирі ймовірності на статус результату:
- ok        : top >= uncertain_threshold -> показуємо категорію;
- uncertain : no_result_threshold <= top < uncertain_threshold -> показуємо до 3 альтернатив, вибір за користувачем;
- no_result : немає знайомих моделі слів або top < no_result_threshold -> чесно повідомляємо, що результату немає.
"""
from __future__ import annotations

from dataclasses import dataclass

from app.domain.categories import CATEGORY_LABELS
from app.domain.models import Alternative, ProviderPrediction, ResultStatus


@dataclass(frozen=True)
class ResultPolicy:
    enabled: bool = True
    uncertain_threshold: float = 0.5
    no_result_threshold: float = 0.15
    max_alternatives: int = 3
    min_alternative_confidence: float = 0.05


def interpret(prediction: ProviderPrediction, policy: ResultPolicy) -> tuple[str, list[Alternative]]:
    ranked = prediction.ranked()
    top_p = ranked[0][1]
    if not policy.enabled:
        return ResultStatus.OK, []
    if not prediction.in_vocabulary or top_p < policy.no_result_threshold:
        return ResultStatus.NO_RESULT, []
    if top_p < policy.uncertain_threshold:
        alternatives = [
            Alternative(code, CATEGORY_LABELS[code], round(p, 3))
            for code, p in ranked[: policy.max_alternatives]
            if p >= policy.min_alternative_confidence
        ]
        return ResultStatus.UNCERTAIN, alternatives
    return ResultStatus.OK, []


def explain(status: str, label: str | None, keywords: list[str], alternatives: list[Alternative]) -> str:
    if status == ResultStatus.NO_RESULT:
        return ("Не вдалося визначити категорію: в описі замало знайомих моделі слів. "
                "Додайте назву товару, наприклад «смартфон», «кросівки», «шампунь».")
    if status == ResultStatus.UNCERTAIN:
        options = " або ".join(f"«{a.category_label}»" for a in alternatives)
        return f"Модель не впевнена. Найімовірніше: {options}. Оберіть правильну категорію."
    if keywords:
        return f"Категорію «{label}» визначено за словами: {', '.join(keywords)}."
    return f"Категорію «{label}» визначено за загальною схожістю опису."
