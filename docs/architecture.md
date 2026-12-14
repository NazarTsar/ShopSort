# Architecture

```mermaid
flowchart TB
    subgraph Mobile["mobile/ (Kotlin, Compose)"]
        S[ClassifyScreen / CategoriesScreen] --> VM[ViewModels: StateFlow UI state]
        VM --> UC[ClassifyProductUseCase: валідація]
        UC --> R[ClassificationRepository interface]
        VM --> CR[CatalogRepository interface]
        R --> RI[RemoteClassificationRepository]
        CR --> CRI[RemoteCatalogRepository]
        RI --> API[ShopSortApi: Retrofit + kotlinx.serialization]
        CRI --> API
        DI[AppContainer: ручний DI] -.-> VM
    end
    subgraph Backend["backend/ (FastAPI)"]
        M[app/main.py: routes, Pydantic, error handlers]
        M --> C[classifier.py: TF-IDF + LogisticRegression]
        M --> E[extractor.py: regex-поля]
        M --> CAT[categories.py: довідник і приклади]
        D[(data/products.csv)] --> C
    end
    API -- "HTTP JSON :8000" --> M
```

## Потік даних основного сценарію

1. `ClassifyScreen` → `ClassifyViewModel.classify()`; стан одразу `Loading` (повторне натискання ігнорується).
2. `ClassifyProductUseCase` обрізає пробіли й перевіряє довжину/наявність літер; невалідний ввід → `AppError.InvalidInput` без мережі.
3. `RemoteClassificationRepository` (Dispatchers.IO) → `POST /api/v1/classify`.
4. Backend: Pydantic-валідація → `classifier.predict` → `extract_fields` → `ClassifyResponse`.
5. DTO → mapper `toDomain()` → `Classification`; винятки → `toAppError()`.
6. ViewModel → `Success` або `Error(message, retryable)`.

## Таймаути

OkHttp: connect 5 с, read 15 с, call 20 с.
