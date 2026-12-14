# Лабораторна робота №2. Базова реалізація мобільного AI-застосунку

## Етап 1. Сценарій

Продавець вводить опис товару → застосунок надсилає його на backend → AI визначає категорію → мобільний екран показує категорію, впевненість моделі, слова-пояснення та виділені поля (бренд, ціна, обсяг). Сценарій обрано тому, що він відповідає головній цінності продукту з роботи №1 і повністю проходить через усі компоненти: mobile → backend → AI → mobile.

## Етап 2. Функціонал

| Поле | Тип | Обов'язкове | Обмеження |
|---|---|---|---|
| `text` | string | так | після `trim` 3–500 символів, містить хоча б одну літеру |

**Успішна відповідь** `200`: `category`, `category_label`, `confidence` (0–1), `keywords[]`, `explanation`, `extracted{price,currency,brand,amount}`, `processing_ms`.

**Помилки:**

| Де | Ситуація | Поведінка |
|---|---|---|
| mobile | порожній / задовгий / лише цифри | запит не надсилається, підказка під полем |
| mobile | backend недоступний, таймаут | `Error` з кнопкою «Повторити» |
| mobile | неправильний JSON | `Error: Сервер повернув некоректну відповідь` |
| backend | невалідне тіло | `422 {"error_code":"validation_error","message":...}` |
| backend | збій AI | `503 {"error_code":"http_error","message":"AI-компонент тимчасово недоступний..."}` без stack trace |

Приклади коректного та некоректного запиту, отримані від запущеного backend:

```http
POST /api/v1/classify
{"text": "Смартфон Samsung 128 ГБ, ціна 12999 грн"}

200 OK
{
  "category": "electronics",
  "category_label": "Електроніка",
  "confidence": 0.926,
  "keywords": ["смартфон", "samsung"],
  "explanation": "Категорію «Електроніка» визначено за словами: смартфон, samsung.",
  "extracted": {"price": 12999.0, "currency": "UAH", "brand": "Samsung", "amount": "128 ГБ"},
  "processing_ms": 3
}
```

```http
POST /api/v1/classify
{"text": "12345"}

422 Unprocessable Entity
{"error_code": "validation_error", "message": "Опис має містити хоча б одну літеру"}
```

Інші перевірені випадки: `{}` → `422 Поле text є обов'язковим`; `"  "` → `422 Опис має містити від 3 до 500 символів`; тіло `{not json` → `422 JSON decode error`.

## Етап 3. Backend

- `backend/app/main.py`: FastAPI, `GET /health`, `POST /api/v1/classify`, Pydantic-моделі, обробники помилок.
- `backend/app/classifier.py`: AI-компонент, TF-IDF (слова 1–2 + символьні n-грами 3–5) + `LogisticRegression` (scikit-learn 1.6.0).
- `backend/app/extractor.py`: виділення бренду, ціни й обсягу регулярними виразами (не AI, а детерміновані правила).
- `backend/data/generate_dataset.py` → `products.csv`: 600 синтетичних описів, 10 категорій, seed 42.
- Конфігурація через змінні середовища: `SHOPSORT_DATASET`, `SHOPSORT_FORCE_AI_ERROR` (див. `.env.example`).
- Перевірка: Swagger UI `http://127.0.0.1:8000/docs`, автотести `pytest` (6 тестів).

## Етап 4. Мобільна частина

- Екран `ClassifyScreen` (Jetpack Compose): поле вводу, кнопка, картки станів `Idle / Loading / Success / Error`.
- `ClassifyViewModel`: стан у `StateFlow`, повтор запиту без перезапуску, ігнорування повторного натискання під час `Loading`.
- `ClassifyProductUseCase`: валідація до мережевого запиту.
- `RemoteClassificationRepository` + Retrofit + kotlinx.serialization: JSON → DTO → доменна модель `Classification` (mapper).
- Помилки перетворюються на категорії `AppError` (Network, Timeout, Server, InvalidInput, InvalidResponse).
- Дозволи: лише `INTERNET`.
- Юніт-тести: `ClassifyProductUseCaseTest`, `ClassifyViewModelTest` (7 тестів, fake-репозиторій, без мережі).

## Етап 5. Інтеграція

| Компонент | Як запустити | Адреса |
|---|---|---|
| Backend | `uvicorn app.main:app --host 0.0.0.0 --port 8000` | `http://127.0.0.1:8000` |
| Емулятор | Android Studio → Run | `http://10.0.2.2:8000/` (значення за замовчуванням) |
| Телефон у Wi-Fi | `gradlew assembleDebug -Pshopsort.apiBaseUrl=http://<IP ноутбука>:8000/` | IP з `ipconfig` |

## Обов'язкові перевірки

| Сценарій | Очікувана поведінка | Як перевірено | Результат |
|---|---|---|---|
| Коректні дані | результат відображається | live API + `test_classify_valid` | ✅ |
| Порожні дані | запит не надсилається / 422 | `ClassifyProductUseCaseTest`, `test_classify_empty_text` | ✅ |
| Backend недоступний | loading завершується, помилка з повтором | `ClassifyViewModelTest.network error is retryable` | ✅ |
| AI повернув помилку | контрольована 503 без секретів | `test_ai_failure_returns_controlled_503` | ✅ |
| Неправильний JSON | клієнт не падає | mapper: `SerializationException` → `InvalidResponse` | ✅ (код) |
| Повторний запит | новий результат без перезапуску | `ClassifyViewModelTest` (retry) | ✅ |

## Перевірка AI-функції

Див. [ai-eval.md](ai-eval.md): 5 валідних прикладів і 1 некоректний, отримано через запущений backend. Точність 4/5. Помилка на «Ноутбук для навчання» (модель обрала «Побутова хімія» з впевненістю 0.20) показує обмеження синтетичного датасету: короткі формулювання зі службовими словами («для») зміщують рішення. Це стало вихідною точкою для роботи №6.

## Безпека

- API-ключів немає (модель локальна); конфігурація лише через env.
- Дані синтетичні; у підказці на екрані є попередження не вводити персональні дані.
- Stack trace лише в логах сервера; клієнт отримує `error_code` + повідомлення.

## Скріншоти

`docs/screenshots/lab2_*.png`: екран результату, помилка недоступного backend, помилка валідації. Скріншоти робляться на емуляторі або телефоні після запуску за README.

## Обмеження поточної версії

- Синтетичний шаблонний датасет: на нетипових формулюваннях якість нижча.
- `confidence` — це ймовірність логістичної регресії на синтетичних даних, а не гарантія правильності.
- Бренди розпізнаються лише зі списку відомих.
- Немає історії результатів (додається в роботі №4).
