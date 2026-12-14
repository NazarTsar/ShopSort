# ShopSort

Мобільний AI-помічник продавця (галузь: торгівля). Користувач вводить опис товару, а застосунок визначає категорію каталогу, пояснює рішення і виділяє бренд, ціну та обсяг.

Репозиторій: https://github.com/NazarTsar/ShopSort · фінальна версія — тег `lab7-final`.

| Частина | Технології |
|---|---|
| `mobile/` | Kotlin, Jetpack Compose, Retrofit, kotlinx.serialization, Room |
| `backend/` | Python 3.12, FastAPI, Pydantic, scikit-learn (TF-IDF + LogisticRegression) |
| `docs/` | звіти лабораторних робіт |

**Швидкий старт:** `1-ЗАПУСТИТИ-СЕРВЕР.bat` → `2-ВІДКРИТИ-ANDROID-STUDIO.bat` → Run. Покроково: [ЯК-ЗАПУСТИТИ.md](ЯК-ЗАПУСТИТИ.md). Усі звіти в одному файлі: `ЗВІТИ.html`.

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

## Готовий APK (лаба 7)

`release/ShopSort-1.0.0-debug.apk` — навчальна **debug-збірка** версії 1.0.0 (тег `lab7-final`), адреса API `http://10.0.2.2:8000/` (емулятор Android).

```powershell
adb install -r release\ShopSort-1.0.0-debug.apk
```

Для фізичного телефона APK треба зібрати зі своєю адресою (див. нижче).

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

## Кроки перевірки

1. `http://127.0.0.1:8000/health` → `{"status":"ok",...}`.
2. У застосунку: «Бездротові навушники Sony з шумозаглушенням, 3499 грн» → «Електроніка», бренд Sony, ціна 3499 грн → запис в «Історії».
3. «Ноутбук для навчання» → «Модель не впевнена» + варіанти → обрати категорію.
4. «asdfgh qwerty» → «Не вдалося визначити категорію» + «Уточнити опис».
5. Зупинити backend → «Сервер недоступний» → запустити → «Повторити».
6. Контрольний набір AI: `cd backend; .\.venv\Scripts\python eval\evaluate.py eval\examples_lab7.json ..\docs\lab7\ai-eval.md --url http://127.0.0.1:8000`.

Модель окремо завантажувати не треба: вона навчається при старті backend з `backend/data/products.csv` (у репозиторії).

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
- [Лаба 7: фінальна інтеграція, перевірки, APK](docs/lab7/report.md) · [план захисту](docs/lab7/defense.md)

Knowledge Base: [docs/](docs/) (`project-overview`, `architecture`, `api-contract`, `ai-component`, `testing`, `ai-instructions` тощо).
