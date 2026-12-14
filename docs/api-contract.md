# API contract (v1)

Base URL: `http://<host>:8000`. Усі помилки мають формат:

```json
{"error_code": "validation_error | ai_unavailable | internal_error | http_error", "message": "Текст для користувача"}
```

## GET /health

`200 {"status": "ok", "provider": "sklearn-tfidf-logreg", "fallback": "keyword-rules", "classes": 10}`

## POST /api/v1/classify

Request:

| Поле | Тип | Обмеження |
|---|---|---|
| `text` | string | обов'язкове; після trim 3–500 символів; ≥ 1 літера |

Response `200`:

| Поле | Тип | Опис |
|---|---|---|
| `category` | string | код категорії (`electronics`, `clothing`, `footwear`, `groceries`, `household`, `beauty`, `home`, `sports`, `toys`, `books`) |
| `category_label` | string | назва українською |
| `confidence` | float 0–1 | ймовірність LogisticRegression для обраного класу |
| `keywords` | string[] | до 3 слів з опису, що найбільше вплинули |
| `explanation` | string | пояснення для користувача |
| `extracted` | object | `price: float?`, `currency: "UAH"/"USD"/"EUR"?`, `brand: string?`, `amount: string?` |
| `provider` | string | `sklearn-tfidf-logreg` або `keyword-rules` (лаба 5) |
| `is_fallback` | bool | `true`, якщо відповів резервний провайдер правил (лаба 5) |
| `processing_ms` | int | час обробки на сервері |

Помилки: `422 validation_error` (невалідне тіло або текст), `503 ai_unavailable` (основний і резервний провайдери недоступні), `500 internal_error`.

## GET /api/v1/categories

Response `200`: масив

```json
[{"code": "electronics", "label": "Електроніка", "examples": ["Смартфон Samsung 128 ГБ, 12999 грн", "..."]}]
```
