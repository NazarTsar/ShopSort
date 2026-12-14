package com.shopsort.app.domain.model

/** Категорії помилок, зрозумілі інтерфейсу. Технічні деталі (stack trace) сюди не потрапляють. */
sealed class AppError(val userMessage: String, val retryable: Boolean) {
    class InvalidInput(message: String) : AppError(message, retryable = false)
    data object Network : AppError("Сервер недоступний. Перевірте, що backend запущено та адресу API.", retryable = true)
    data object Timeout : AppError("Сервер не відповів вчасно. Спробуйте ще раз.", retryable = true)
    class Server(message: String) : AppError(message, retryable = true)
    data object InvalidResponse : AppError("Сервер повернув некоректну відповідь.", retryable = true)
    data object Unknown : AppError("Сталася неочікувана помилка.", retryable = true)
}

/** Обгортка для передачі [AppError] через kotlin.Result. */
class AppException(val error: AppError) : Exception(error.userMessage)
