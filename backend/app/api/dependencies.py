"""Composition root: створення провайдерів і сервісу. Підміна в тестах: app.dependency_overrides."""
from __future__ import annotations

from functools import lru_cache

from app.core.config import Settings
from app.domain.interfaces import CategoryProvider
from app.infrastructure.extractor import RegexFieldExtractor
from app.infrastructure.providers.failing_provider import FailingProvider
from app.infrastructure.providers.keyword_provider import KeywordProvider
from app.services.classification_service import ClassificationService
from app.services.result_policy import ResultPolicy


@lru_cache
def get_settings() -> Settings:
    return Settings.from_env()


def build_primary_provider(settings: Settings) -> CategoryProvider:
    if settings.force_ai_error:
        return FailingProvider()
    if settings.provider == "mock":
        return KeywordProvider()
    if settings.provider == "sklearn":
        # Імпорт тут: scikit-learn потрібен лише для real-провайдера.
        from app.infrastructure.providers.sklearn_provider import SklearnProvider

        return SklearnProvider(settings.dataset_path)
    raise ValueError(f"Unknown SHOPSORT_PROVIDER={settings.provider!r}")


def build_service(settings: Settings) -> ClassificationService:
    return ClassificationService(
        provider=build_primary_provider(settings),
        extractor=RegexFieldExtractor(),
        fallback=KeywordProvider() if settings.fallback_enabled else None,
        timeout_s=settings.provider_timeout_s,
        policy=ResultPolicy(
            enabled=settings.uncertainty_handling,
            uncertain_threshold=settings.uncertain_threshold,
            no_result_threshold=settings.no_result_threshold,
        ),
    )


@lru_cache
def get_service() -> ClassificationService:
    return build_service(get_settings())
