# Лабораторна робота №3. Vibe Coding та Knowledge Base

Coding agent: Claude Code (модель Claude). Knowledge Base лежить у `docs/` (9 файлів + `ai-instructions.md`).

## 1. Knowledge Base

| Файл | Зміст |
|---|---|
| [project-overview.md](../project-overview.md) | проблема, користувач, сценарій, межі MVP |
| [requirements.md](../requirements.md) | реалізовані та заплановані вимоги, критерії готовності |
| [architecture.md](../architecture.md) | компоненти mobile/backend/AI, потік даних, таймаути |
| [api-contract.md](../api-contract.md) | endpoints, моделі, формат помилок |
| [ai-component.md](../ai-component.md) | модель, пояснення, обмеження, fallback |
| [testing.md](../testing.md) | команди тестів, автотести, ручні сценарії |
| [known-limitations.md](../known-limitations.md) | дефекти, борг, ризики |
| [decisions.md](../decisions.md) | технічні рішення та причини |
| [ai-instructions.md](../ai-instructions.md) | правила для coding agent |

## 2. Задача і два плани

**Задача:** «Додай у застосунок довідник категорій з прикладами описів, щоб користувач бачив, які категорії підтримуються, і міг підставити приклад у поле вводу».

### План A: без контексту

Промпт містив лише текст задачі, без репозиторію і Knowledge Base. Нижче наведено типову відповідь агента в такому режимі; щоб відтворити, достатньо надіслати той самий промпт у новому чаті.

1. Створити в Android `res/values/categories.xml` масив категорій і прикладів.
2. Додати `CategoriesActivity` з `RecyclerView` та адаптером.
3. Передавати вибраний приклад у `MainActivity` через `Intent` extras / `startActivityForResult`.
4. Додати кнопку меню в `MainActivity` (`onCreateOptionsMenu`).
5. За бажанням додати Room-таблицю категорій для кешування.

### План B: з Knowledge Base

Промпт: «Прочитай `docs/ai-instructions.md`, `architecture.md`, `api-contract.md`. Запропонуй мінімальний план із переліком файлів і критеріями готовності».

1. **Backend.** `categories.py`: додати `CATEGORY_EXAMPLES` поруч з `CATEGORY_LABELS` (єдине джерело правди). `main.py`: `GET /api/v1/categories` → `list[CategoryInfo]`. Тест: 10 категорій, кожен приклад класифікується у свою категорію.
2. **Mobile data.** `CategoryDto`, `ShopSortApi.categories()`, інтерфейс `CatalogRepository` + `RemoteCatalogRepository` (той самий `toAppError()`).
3. **Mobile presentation.** `CategoriesViewModel` (Loading/Success/Error + повтор), `CategoriesScreen` на Compose; навігація через `navigation-compose` (залежність уже є); `ClassifyViewModel.useExample()`.
4. **Тести.** `CategoriesViewModelTest` з fake-репозиторієм; регресія `ClassifyViewModelTest`.
5. **Документація.** `api-contract.md`, `architecture.md`, `requirements.md` (FR-8), `testing.md`.

Критерії готовності: `pytest` і `gradlew testDebugUnitTest assembleDebug` зелені; тап по прикладу підставляє текст і скидає старий результат; помилка мережі в довіднику має кнопку повтору.

### Порівняння

| Критерій | План A (без контексту) | План B (з KB) |
|---|---|---|
| Стек UI | Views + RecyclerView + Activity (не відповідає проєкту) | Compose + navigation-compose (як у проєкті) |
| Джерело даних | дублювання категорій у `strings.xml` | один довідник на backend, mobile його читає |
| Узгодженість з моделлю | приклади можуть не збігатися з класами моделі | тест перевіряє, що кожен приклад класифікується правильно |
| Архітектура | логіка в Activity | Repository interface + ViewModel, ручний DI |
| Помилки мережі | не розглянуто | `AppError` + повтор |
| Зайві зміни | Room-кеш (не потрібен) | немає |
| Документація | не згадано | оновлення 4 файлів KB |
| Тести | не згадано | backend + mobile |

**Висновок.** Без контексту агент зробив неправильні припущення про UI-стек (Views замість Compose), дублював дані на клієнті і запропонував зайву залежність. Найбільше на план вплинули `architecture.md` (шари і DI), `api-contract.md` (формат і місце нового endpoint) та правила 4–6 і 8 з `ai-instructions.md`.

## 3. Реалізація малими кроками

| Крок | Commit | Перевірка |
|---|---|---|
| 1. Backend endpoint + тест | `lab3: GET /api/v1/categories...` | `pytest`: 8 passed |
| 2. Mobile data + ViewModel + екран + навігація + тест | `lab3: екран довідника категорій...` | `gradlew testDebugUnitTest assembleDebug`: BUILD SUCCESSFUL |
| 3. Knowledge Base і звіт | `lab3: Knowledge Base...` | ревізія відповідності коду |

### Перегляд git diff

- Перевірено: нових залежностей немає (`navigation-compose` був у `libs.versions.toml` з лаби 2).
- Відхилено ідею кешувати довідник у Room: дані статичні, кеш не потрібен.
- Виправлено: тест backend виявив би приклад, що класифікується в іншу категорію. Усі 20 прикладів пройшли.
- Секретів і випадкових файлів у diff немає (`local.properties`, `.venv`, `build/` у `.gitignore`).

## 4. Збережені prompts

| # | Тип | Prompt | Результат |
|---|---|---|---|
| 1 | Аналіз | «Прочитай docs/ і поясни структуру репозиторію, потік даних classify і які файли релевантні для нового екрана» | агент правильно описав шари mobile та `main.py`/`categories.py` на backend |
| 2 | План | «Склади мінімальний план додавання довідника категорій, перелік файлів і критерії готовності, дотримуйся ai-instructions.md» | план B вище |
| 3 | Реалізація | «Виконай крок 1 плану: лише backend endpoint і тест, без рефакторингу main.py» | 2 файли змінено, 1 тест додано |
| 4 | Debugging | «Тест ClassifyViewModelTest `double click` падає: знайди першопричину» | причина: `Loading` виставлявся всередині корутини; виправлено синхронним присвоєнням до `launch` |
| 5 | Тестування | «Додай тест, що приклади довідника класифікуються в свою категорію, і тест ViewModel довідника з fake-репозиторієм» | `test_categories.py`, `CategoriesViewModelTest` |
| 6 | Підсумок | «Перелічи змінені файли, команди перевірки та ризики» | розділ 3 цього звіту |

## 5. Перевірка результату

- Попередній сценарій лаби 2 працює: усі тести `test_api.py` і `ClassifyViewModelTest` зелені.
- Нова функція: успіх і помилка мережі з повтором покрито `CategoriesViewModelTest`.
- API mobile і backend сумісні: `CategoryDto(code, label, examples)` ↔ `CategoryInfo`.
