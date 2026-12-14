"""Провайдер, що завжди падає: для демонстрації і тестів збою основного AI (SHOPSORT_FORCE_AI_ERROR=true)."""
from app.domain.models import ProviderPrediction


class FailingProvider:
    name = "failing"

    async def predict(self, text: str) -> ProviderPrediction:
        raise RuntimeError("Simulated AI provider failure")
