"""Централізована конфігурація: усі параметри читаються з env лише тут."""
from __future__ import annotations

import os
from dataclasses import dataclass
from pathlib import Path

BASE_DIR = Path(__file__).resolve().parent.parent.parent


def _bool(value: str | None, default: bool) -> bool:
    if value is None:
        return default
    return value.strip().lower() in {"1", "true", "yes", "on"}


@dataclass(frozen=True)
class Settings:
    provider: str = "sklearn"              # sklearn | mock
    dataset_path: str = str(BASE_DIR / "data" / "products.csv")
    provider_timeout_s: float = 2.0
    fallback_enabled: bool = True
    force_ai_error: bool = False           # демонстрація збою основного AI
    # Лаба 6: нижче uncertain_threshold результат "невпевнений", нижче no_result_threshold
    # або без жодного знайомого слова - "немає результату".
    # uncertainty_handling=false відтворює поведінку версії до лаби 6 (baseline для порівняння).
    uncertainty_handling: bool = True
    uncertain_threshold: float = 0.5
    no_result_threshold: float = 0.15

    @classmethod
    def from_env(cls) -> "Settings":
        return cls(
            uncertainty_handling=_bool(os.getenv("SHOPSORT_UNCERTAINTY_HANDLING"), cls.uncertainty_handling),
            uncertain_threshold=float(os.getenv("SHOPSORT_UNCERTAIN_THRESHOLD", cls.uncertain_threshold)),
            no_result_threshold=float(os.getenv("SHOPSORT_NO_RESULT_THRESHOLD", cls.no_result_threshold)),
            provider=os.getenv("SHOPSORT_PROVIDER", cls.provider).strip().lower(),
            dataset_path=os.getenv("SHOPSORT_DATASET", cls.dataset_path),
            provider_timeout_s=float(os.getenv("SHOPSORT_PROVIDER_TIMEOUT_S", cls.provider_timeout_s)),
            fallback_enabled=_bool(os.getenv("SHOPSORT_FALLBACK_ENABLED"), cls.fallback_enabled),
            force_ai_error=_bool(os.getenv("SHOPSORT_FORCE_AI_ERROR"), cls.force_ai_error),
        )
