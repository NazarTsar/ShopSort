from app.api.dependencies import build_primary_provider, build_service
from app.core.config import Settings
from app.infrastructure.providers.failing_provider import FailingProvider
from app.infrastructure.providers.keyword_provider import KeywordProvider


def test_settings_from_env(monkeypatch):
    monkeypatch.setenv("SHOPSORT_PROVIDER", "MOCK")
    monkeypatch.setenv("SHOPSORT_PROVIDER_TIMEOUT_S", "0.5")
    monkeypatch.setenv("SHOPSORT_FALLBACK_ENABLED", "false")
    s = Settings.from_env()
    assert s.provider == "mock" and s.provider_timeout_s == 0.5 and s.fallback_enabled is False


def test_composition_root_selects_implementations():
    assert isinstance(build_primary_provider(Settings(provider="mock")), KeywordProvider)
    assert isinstance(build_primary_provider(Settings(force_ai_error=True)), FailingProvider)
    assert build_service(Settings(provider="mock", fallback_enabled=False)).fallback is None
