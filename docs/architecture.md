# Architecture

```mermaid
flowchart TB
    subgraph Mobile["mobile/ (Kotlin, Compose)"]
        S[ClassifyScreen / CategoriesScreen / HistoryScreens] --> VM[ViewModels: StateFlow UI state]
        VM --> UC[ClassifyProductUseCase: валідація]
        UC --> R[ClassificationRepository interface]
        UC -- "лише успіх" --> HR[HistoryRepository interface]
        HR --> RHR[RoomHistoryRepository] --> DB[(Room: shopsort.db)]
        VM --> CR[CatalogRepository interface]
        R --> RI[RemoteClassificationRepository]
        CR --> CRI[RemoteCatalogRepository]
        RI --> API[ShopSortApi: Retrofit + kotlinx.serialization]
        CRI --> API
        DI[AppContainer: ручний DI] -.-> VM
    end
    subgraph Backend["backend/ (FastAPI)"]
        RT[api/routes] -->|Depends| SVC[services/ClassificationService]
        SVC --> P{{CategoryProvider Protocol}}
        P --> SK[SklearnProvider: TF-IDF + LogReg]
        P --> KW[KeywordProvider: mock / fallback]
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
4. Backend: Pydantic-схема → `ClassificationService.classify`: валідація → провайдер з таймаутом → перевірка прогнозу → (за потреби) fallback → виділення полів → `ClassificationResult` → `ClassifyResponse`.
5. DTO → mapper `toDomain()` → `Classification`; винятки → `toAppError()`.
6. Use case зберігає успішний результат у Room (`history`); помилки не зберігаються.
7. ViewModel → `Success` або `Error(message, retryable)`.
8. `HistoryScreen` спостерігає `Flow` з Room; деталі показують збережений результат без повторного виклику AI.

## Конфігурація

Backend: `SHOPSORT_PROVIDER`, `SHOPSORT_DATASET`, `SHOPSORT_PROVIDER_TIMEOUT_S`, `SHOPSORT_FALLBACK_ENABLED`, `SHOPSORT_FORCE_AI_ERROR` (`backend/.env.example`).
Mobile: Gradle-властивість `shopsort.apiBaseUrl` → `BuildConfig.API_BASE_URL`.

## Таймаути

OkHttp: connect 5 с, read 15 с, call 20 с. Backend: таймаут провайдера 2 с (`SHOPSORT_PROVIDER_TIMEOUT_S`).
