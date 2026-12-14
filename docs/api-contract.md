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
| `status` | string | `ok` — впевнений результат; `uncertain` — модель не впевнена, див. `alternatives`; `no_result` — придатного результату немає (лаба 6) |
| `category` | string \| null | код категорії (`electronics`, `clothing`, `footwear`, `groceries`, `household`, `beauty`, `home`, `sports`, `toys`, `books`); `null` при `no_result` |
| `category_label` | string \| null | назва українською; `null` при `no_result` |
| `confidence` | float 0–1 \| null | ймовірність LogisticRegression для обраного класу; `null` при `no_result` |
| `alternatives` | `{category, category_label, confidence}[]` | до 3 найімовірніших категорій; непорожній при `uncertain`, порожній при `ok`/`no_result` (лаба 6) |
| `keywords` | string[] | до 3 слів з опису, що найбільше вплинули (без службових слів) |
| `explanation` | string | пояснення для користувача |
| `extracted` | object | `price: float?`, `currency: "UAH"/"USD"/"EUR"?`, `brand: string?`, `amount: string?` |
| `provider` | string | `sklearn-tfidf-logreg` або `keyword-rules` (лаба 5) |
| `is_fallback` | bool | `true`, якщо відповів резервний провайдер правил (лаба 5) |
| `processing_ms` | int | час обробки на сервері |

Правила статусу (`ResultPolicy`, лаба 6): `no_result`, якщо в описі немає жодного знайомого моделі слова або `confidence < 0.15`; `uncertain`, якщо `confidence < 0.5`; інакше `ok`. Пороги — `SHOPSORT_UNCERTAIN_THRESHOLD`, `SHOPSORT_NO_RESULT_THRESHOLD`; `SHOPSORT_UNCERTAINTY_HANDLING=false` повертає поведінку до лаби 6 (завжди `ok`). `no_result` — це **не помилка**: HTTP 200, клієнт пропонує уточнити опис і не зберігає запис в історію.

Приклад `uncertain`:

```json
{"status": "uncertain", "category": "household", "category_label": "Побутова хімія", "confidence": 0.2,
 "alternatives": [{"category": "household", "category_label": "Побутова хімія", "confidence": 0.2},
                  {"category": "electronics", "category_label": "Електроніка", "confidence": 0.18}],
 "keywords": ["ноутбук"], "explanation": "Модель не впевнена. Оберіть категорію з варіантів.", "extracted": {},
 "provider": "sklearn-tfidf-logreg", "is_fallback": false, "processing_ms": 6}
```

Приклад `no_result`: `{"status": "no_result", "category": null, "category_label": null, "confidence": null, "alternatives": [], ...}`.

Помилки: `422 validation_error` (невалідне тіло або текст), `503 ai_unavailable` (основний і резервний провайдери недоступні), `500 internal_error`.

## GET /api/v1/categories

Response `200`: масив

```json
[{"code": "electronics", "label": "Електроніка", "examples": ["Смартфон Samsung 128 ГБ, 12999 грн", "..."]}]
```
