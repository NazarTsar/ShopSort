from fastapi import APIRouter, Depends

from app.api.dependencies import get_service
from app.schemas.classify import ClassifyRequest, ClassifyResponse, ErrorResponse
from app.services.classification_service import ClassificationService

router = APIRouter(prefix="/api/v1", tags=["classify"])


@router.post(
    "/classify",
    response_model=ClassifyResponse,
    responses={422: {"model": ErrorResponse}, 503: {"model": ErrorResponse}},
)
async def classify(
    request: ClassifyRequest,
    service: ClassificationService = Depends(get_service),
) -> ClassifyResponse:
    return ClassifyResponse.from_domain(await service.classify(request.text))
