# ShopSort

Мобільний AI-помічник продавця (галузь: торгівля). Користувач вводить опис товару, а застосунок визначає категорію каталогу, пояснює рішення і виділяє бренд, ціну та обсяг.

| Частина | Технології |
|---|---|
| `mobile/` | Kotlin, Jetpack Compose, Retrofit, kotlinx.serialization, Room |
| `backend/` | Python 3.12, FastAPI, Pydantic, scikit-learn (TF-IDF + LogisticRegression) |
| `docs/` | звіти лабораторних робіт |

## Вимоги до середовища

- Python 3.12
- Android Studio 2026.2+ (AGP 9.5, Gradle 9.6, JDK 17+; підійде вбудований JBR)
- Android SDK Platform 37.1 (Gradle завантажить автоматично)

## Запуск backend

```powershell
cd backend
python -m venv .venv
.\.venv\Scripts\activate
pip install -r requirements.txt
python data\generate_dataset.py        # створює data/products.csv (вже є в репозиторії)
uvicorn app.main:app --host 0.0.0.0 --port 8000
```

Перевірка: `http://127.0.0.1:8000/health`, Swagger UI: `http://127.0.0.1:8000/docs`.
Тести: `pytest`.

Конфігурація через змінні середовища (див. `backend/.env.example`), наприклад демонстрація збою AI:

```powershell
$env:SHOPSORT_FORCE_AI_ERROR = "true"      # основна модель "падає", відповідає fallback
$env:SHOPSORT_FALLBACK_ENABLED = "false"   # і без fallback -> 503 та кнопка "Повторити" в застосунку
uvicorn app.main:app --host 0.0.0.0 --port 8000
```

**Лаба 5:** обрано **варіант Б (FastAPI backend architecture)**, сценарій `POST /api/v1/classify`, розширення: fallback provider. Структура: `app/api`, `app/schemas`, `app/domain`, `app/services`, `app/infrastructure/providers`, `app/core`.

**Лаба 6:** обрано **варіант А (розширення AI-функції)**: обробка невпевненого результату. Відповідь має `status` (`ok` / `uncertain` / `no_result`) і `alternatives`; у застосунку можна обрати категорію з варіантів, а «немає результату» показується окремо від помилки. Порівняння до/після: `$env:SHOPSORT_UNCERTAINTY_HANDLING = "false"` повертає стару поведінку.

## Запуск Android

1. Відкрити папку `mobile/` в Android Studio і дочекатися Gradle Sync.
2. Запустити конфігурацію `app` на емуляторі: адреса backend за замовчуванням `http://10.0.2.2:8000/`.
3. Для фізичного телефону в тій самій Wi-Fi мережі вказати IP ноутбука (`ipconfig`) у `mobile/gradle.properties`:
   `shopsort.apiBaseUrl=http://192.168.x.x:8000/` або при збірці: `.\gradlew assembleDebug -Pshopsort.apiBaseUrl=http://192.168.x.x:8000/`.
   На ноутбуці слід дозволити вхідні з'єднання на порт 8000 у брандмауері Windows.

Збірка і тести з командного рядка:

```powershell
cd mobile
.\gradlew testDebugUnitTest assembleDebug
# APK: mobile/app/build/outputs/apk/debug/app-debug.apk
```

## API

| Метод | Шлях | Опис |
|---|---|---|
| GET | `/health` | доступність сервісу |
| POST | `/api/v1/classify` | `{"text": "..."}` → статус, категорія, впевненість, альтернативи, пояснення, виділені поля |
| GET | `/api/v1/categories` | довідник категорій з прикладами |

Повний контракт: [docs/api-contract.md](docs/api-contract.md).

Приклади запитів і відповідей: [docs/lab2/report.md](docs/lab2/report.md).

## Звіти

- [Лаба 1: концепція](docs/lab1/report.md)
- [Лаба 2: MVP](docs/lab2/report.md)
- [Лаба 3: Knowledge Base і vibe coding](docs/lab3/report.md)
- [Лаба 4: локальна історія (Room)](docs/lab4/report.md)
- [Лаба 5: архітектура backend, DI, fallback](docs/lab5/report.md)
- [Лаба 6: невпевнений результат, альтернативи, «немає результату»](docs/lab6/report.md)

Knowledge Base: [docs/](docs/) (`project-overview`, `architecture`, `api-contract`, `ai-component`, `testing`, `ai-instructions` тощо).
