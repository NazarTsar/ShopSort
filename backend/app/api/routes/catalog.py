from fastapi import APIRouter, Depends

from app.api.dependencies import get_service
from app.domain.categories import CATEGORY_EXAMPLES, CATEGORY_LABELS
from app.schemas.classify import CategoryInfo
from app.services.classification_service import ClassificationService

router = APIRouter(tags=["catalog"])


@router.get("/health")
def health(service: ClassificationService = Depends(get_service)) -> dict:
    return {
        "status": "ok",
        "provider": service.provider.name,
        "fallback": service.fallback.name if service.fallback else None,
        "classes": len(CATEGORY_LABELS),
    }


@router.get("/api/v1/categories", response_model=list[CategoryInfo])
def categories() -> list[CategoryInfo]:
    return [
        CategoryInfo(code=code, label=label, examples=CATEGORY_EXAMPLES.get(code, []))
        for code, label in CATEGORY_LABELS.items()
    ]
