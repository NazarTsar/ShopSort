# Лабораторна робота №5. Оптимізація архітектури (варіант Б: FastAPI backend)

**Варіант:** Б, архітектура backend на FastAPI.
**Сценарій:** `POST /api/v1/classify`: класифікація опису товару.
**Розширення:** fallback provider для контрольованої відповіді при збої або таймауті основного AI.

Mobile-клієнт уже з лаби 2 має розділення Screen → ViewModel → UseCase → Repository interface з ручним DI і fake-репозиторіями в тестах, тому для рефакторингу обрано backend, де відповідальності були змішані.

## 1. Проблеми початкової реалізації (стан після лаби 3, тег `lab3`)

| # | Проблема | Де (тег `lab3`) |
|---|---|---|
| P1 | Endpoint `classify` одночасно викликає AI, формує текст пояснення, виділяє поля, рахує час і формує відповідь | `backend/app/main.py`, функція `classify` |
| P2 | Глобальний `classifier = ProductClassifier(...)` створюється під час імпорту модуля: тести не можуть підставити іншу реалізацію і завжди навчають справжню модель | `backend/app/main.py`, рядок `classifier = ProductClassifier(DATASET_PATH)` |
| P3 | Router напряму залежить від конкретного класу scikit-learn; немає інтерфейсу провайдера | `from app.classifier import ProductClassifier` у `main.py` |
| P4 | Конфігурація читається через `os.getenv` на рівні модуля, прапорець збою перевіряється всередині endpoint | `DATASET_PATH`, `FORCE_AI_ERROR` у `main.py` |
| P5 | Прикладна логіка кидає `HTTPException(503)`, тобто знає про HTTP | `main.py`, блок `except Exception` |
| P6 | Тест збою AI використовував `monkeypatch` глобального об'єкта, а не DI | `backend/tests/test_api.py` (лаба 2) |

Поведінку до рефакторингу зафіксовано regression-тестами `tests/test_api.py` і `tests/test_categories.py` (8 тестів); вони пройшли і після рефакторингу.

## 2. План рефакторингу і файли

1. `core/config.py`: `Settings.from_env()`, усі env-змінні в одному місці.
2. `domain/`: `models.py` (dataclasses `ProviderPrediction`, `ClassificationResult`, `ExtractedFields`), `errors.py` (`InvalidInputError`, `ProviderUnavailableError`), `interfaces.py` (`CategoryProvider` Protocol, `FieldExtractor`), `categories.py` (переміщено).
3. `infrastructure/providers/`: `sklearn_provider.py` (**RealProvider**, переміщено з `classifier.py`), `keyword_provider.py` (**MockProvider** і fallback), `failing_provider.py` (імітація збою).
4. `services/classification_service.py`: валідація, виклик провайдера з таймаутом, перевірка відповіді, fallback, формування результату.
5. `schemas/classify.py`: Pydantic request/response окремо від доменних моделей (`ClassifyResponse.from_domain`).
6. `api/dependencies.py` (composition root + `Depends`), `api/error_handlers.py` (domain errors → HTTP), `api/routes/classify.py`, `api/routes/catalog.py`.
7. `main.py`: лише `create_app()`.

## 3. Нова структура

```
backend/app/
├── main.py                      create_app(), lifespan (прогрів моделі)
├── api/
│   ├── dependencies.py          get_settings, build_service, get_service (Depends)
│   ├── error_handlers.py        DomainError → 422/503, {error_code, message}
│   └── routes/ classify.py, catalog.py
├── schemas/classify.py          Pydantic schemas
├── domain/ models.py, errors.py, interfaces.py, categories.py
├── services/classification_service.py
├── infrastructure/
│   ├── extractor.py             RegexFieldExtractor
│   └── providers/ sklearn_provider.py, keyword_provider.py, failing_provider.py
└── core/ config.py, logging.py
```

```mermaid
flowchart TB
    R["FastAPI Router (routes/classify.py)"] -->|Depends(get_service)| S[ClassificationService]
    S --> I{{"CategoryProvider (Protocol)"}}
    I --> RP["SklearnProvider (Real)"]
    I --> MP["KeywordProvider (Mock / Fallback)"]
    I --> FP["FailingProvider (демо збою)"]
    S --> X{{FieldExtractor}} --> RX[RegexFieldExtractor]
    S -. DomainError .-> EH[error_handlers.py] --> HTTP["422 / 503 JSON"]
    C[core/config.py Settings] --> D[api/dependencies.py] --> S
```

## 4. Відповідальність після рефакторингу

| Компонент | Відповідальність |
|---|---|
| Router | прийняти `ClassifyRequest`, викликати service, повернути `ClassifyResponse` |
| Schemas | HTTP-контракт, валідація полів Pydantic |
| ClassificationService | сценарій: валідація → провайдер (таймаут) → перевірка відповіді → fallback → результат |
| Providers | лише прогноз; scikit-learn імпортується тільки в `SklearnProvider` |
| error_handlers | єдине перетворення помилок на HTTP, без stack trace |
| dependencies | вибір реалізацій за `Settings` (`SHOPSORT_PROVIDER=sklearn|mock`) |

## 5. Обробка помилок

| Ситуація | Domain | HTTP |
|---|---|---|
| Невалідний текст | `InvalidInputError` | 422 `validation_error` |
| Провайдер кинув виняток / таймаут / невідома категорія, fallback вимкнено | `ProviderUnavailableError` | 503 `ai_unavailable` |
| Основний провайдер збоїть, fallback увімкнено | — | 200, `is_fallback: true` |
| Непередбачена помилка | — | 500 `internal_error` (деталі лише в лог) |

## 6. Розширення: fallback provider

Якщо основний провайдер кидає виняток, перевищує `SHOPSORT_PROVIDER_TIMEOUT_S` або повертає некоректні дані, сервіс викликає `KeywordProvider`. Відповідь позначається `provider: "keyword-rules"`, `is_fallback: true`, а в пояснення додається примітка. Нові поля у відповіді лише додаються, тому mobile-клієнт сумісний (`ignoreUnknownKeys = true`).

Живий запуск з `SHOPSORT_FORCE_AI_ERROR=true`:

```json
GET /health -> {"status":"ok","provider":"failing","fallback":"keyword-rules","classes":10}
POST /api/v1/classify {"text":"Гантелі розбірні 20 кг"} ->
{"category":"sports","category_label":"Спорт і відпочинок","confidence":0.55,"keywords":["гантелі"],
 "explanation":"Категорію «Спорт і відпочинок» визначено за словами: гантелі. Відповідь резервного алгоритму (основна модель недоступна).",
 "extracted":{"price":null,"currency":null,"brand":null,"amount":"20 кг"},"provider":"keyword-rules","is_fallback":true,"processing_ms":3}
```

## 7. Автотести (18, усі зелені)

| Файл | Тести | Реальна модель? |
|---|---|---|
| `test_service.py` | успіх зі stub; невалідний ввід не доходить до провайдера; збій → domain error; невідома категорія від провайдера → контрольована помилка; mock-провайдер взаємозамінний; **fallback при збої**; **fallback при таймауті**; обидва провайдери впали | ні |
| `test_config.py` | читання env; composition root обирає реалізації | ні |
| `test_api.py` | regression HTTP + 503 через `dependency_overrides` | так |
| `test_categories.py` | довідник + узгодженість прикладів з моделлю | так |

Команда: `cd backend; .\.venv\Scripts\python -m pytest -q`.

## 8. Висновок

**Переваги:** сценарій тестується без scikit-learn і без навчання моделі; заміна AI (наприклад, на LLM API) зводиться до нового класу з методом `predict` і одного рядка в `dependencies.py`; помилки обробляються в одному місці; fallback додано без змін у router.

**Обмеження і борг:**
- `confidence` fallback-провайдера є згладженою часткою збігів правил, а не ймовірністю; mobile поки показує її так само, як ймовірність моделі (виправлено в лабі 6).
- Модель навчається при старті процесу; для великого датасету потрібне збереження артефакту моделі.
- `asyncio.wait_for` не зупиняє потік scikit-learn після таймауту, а лише припиняє очікування.
- Немає request_id у логах.
