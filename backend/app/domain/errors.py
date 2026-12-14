"""Доменні помилки. HTTP-коди призначаються централізовано в api/error_handlers.py."""


class DomainError(Exception):
    code = "domain_error"

    def __init__(self, message: str):
        super().__init__(message)
        self.message = message


class InvalidInputError(DomainError):
    code = "validation_error"


class ProviderUnavailableError(DomainError):
    """AI-провайдер недоступний, перевищив таймаут або повернув некоректну відповідь."""
    code = "ai_unavailable"
