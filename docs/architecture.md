# Architecture (фінальна версія, лаба 7)

AI виконується на **backend** (локальна модель scikit-learn на ноутбуці); Android-застосунок звертається до нього по HTTP у локальній мережі.

```mermaid
flowchart TB
    subgraph Mobile["mobile/ (Kotlin, Compose)"]
        S[ClassifyScreen / CategoriesScreen / HistoryScreens] --> VM[ViewModels: StateFlow UI state]
        VM --> UC[ClassifyProductUseCase: валідація]
        VM --> CA[ChooseAlternativeUseCase]
        UC --> R[ClassificationRepository interface]
        UC -- "ok / uncertain" --> HR[HistoryRepository interface]
        CA --> HR
        HR --> RHR[RoomHistoryRepository] --> DB[(Room v2: shopsort.db)]
        VM --> CR[CatalogRepository interface]
        R --> RI[RemoteClassificationRepository]
        CR --> CRI[RemoteCatalogRepository]
        RI --> API[ShopSortApi: Retrofit + kotlinx.serialization]
        CRI --> API
        DI[AppContainer: ручний DI] -.-> VM
    end
    subgraph Backend["backend/ (FastAPI)"]
        RT[api/routes] -->|Depends| SVC[services/ClassificationService]
        SVC --> PRE[preprocessing.validate_text]
        SVC --> P{{CategoryProvider Protocol}}
        P --> SK[SklearnProvider: TF-IDF + LogReg]
        P --> KW[KeywordProvider: mock / fallback]
        SVC --> POL[ResultPolicy: ok / uncertain / no_result]
        SVC --> EX[RegexFieldExtractor]
        SVC -. DomainError .-> EH[api/error_handlers]
        CFG[core/config Settings] --> DEP[api/dependencies] --> SVC
        D[(data/products.csv)] --> SK
    end
    API -- "HTTP JSON :8000" --> RT
```

## Потік даних основного сценарію

1. `ClassifyScreen` → `ClassifyViewModel.classify()`; стан одразу `Loading` (повторне натискання ігнорується).
2. `ClassifyProductUseCase` обрізає пробіли й перевіряє довжину/наявність літер; невалідний ввід → `AppError.InvalidInput` без мережі.
3. `RemoteClassificationRepository` (Dispatchers.IO) → `POST /api/v1/classify`.
4. Backend: Pydantic-схема → `ClassificationService.classify`: preprocessing → провайдер з таймаутом → перевірка прогнозу → (за потреби) fallback → `ResultPolicy` (статус, альтернативи, пояснення) → виділення полів → `ClassifyResponse`.
5. DTO → mapper `toDomain()` (перевірка статусу й обов'язкових полів) → `Classification`; винятки → `toAppError()`.
6. Use case зберігає `ok` і `uncertain` у Room; `no_result` і помилки не зберігаються.
7. ViewModel → `Success` (з кнопками альтернатив, якщо `uncertain`), `NoResult` («Уточнити опис») або `Error(message, retryable)` («Повторити»).
8. Вибір альтернативи → `ChooseAlternativeUseCase` → `history.setUserChoice`.
9. `HistoryScreen` спостерігає `Flow` з Room; деталі показують збережений результат без повторного виклику AI.

## Конфігурація

Backend: `SHOPSORT_PROVIDER`, `SHOPSORT_DATASET`, `SHOPSORT_PROVIDER_TIMEOUT_S`, `SHOPSORT_FALLBACK_ENABLED`, `SHOPSORT_FORCE_AI_ERROR`, `SHOPSORT_UNCERTAINTY_HANDLING`, `SHOPSORT_UNCERTAIN_THRESHOLD`, `SHOPSORT_NO_RESULT_THRESHOLD` (`backend/.env.example`).
Mobile: Gradle-властивість `shopsort.apiBaseUrl` → `BuildConfig.API_BASE_URL`.

## Таймаути

OkHttp: connect 5 с, read 15 с, call 20 с (нескінченного очікування немає). Backend: таймаут провайдера 2 с (`SHOPSORT_PROVIDER_TIMEOUT_S`).

## Дозволи

Лише `INTERNET` (звичайний дозвіл, видається при встановленні, без діалогу). Runtime-дозволів (камера, геолокація, сховище) застосунок не потребує.
