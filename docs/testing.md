# Testing

## Команди

```powershell
# backend
cd backend; .\.venv\Scripts\python -m pytest -q
# прогін контрольних прикладів AI (backend запущено)
.\.venv\Scripts\python eval\evaluate.py eval\examples_lab2.json ..\docs\lab2\ai-eval.md --url http://127.0.0.1:8000

# mobile
cd mobile; .\gradlew testDebugUnitTest
```

## Автотести

| Файл | Що перевіряє |
|---|---|
| `backend/tests/test_api.py` | regression HTTP: health, валідний запит, порожній/відсутній/цифровий текст, 503 через `dependency_overrides` |
| `backend/tests/test_service.py` | сервіс без реальної моделі: stub/mock провайдери, валідація, некоректна відповідь провайдера, fallback при збої і таймауті |
| `backend/tests/test_config.py` | читання env, composition root |
| `backend/tests/test_categories.py` | довідник категорій: 10 категорій, приклади класифікуються у свою категорію |
| `mobile/.../ClassifyProductUseCaseTest` | валідація до мережі, trim |
| `mobile/.../ClassifyViewModelTest` | Idle→Loading→Success, retry після помилки, подвійне натискання, reset |
| `mobile/.../CategoriesViewModelTest` | завантаження довідника, помилка і повтор |
| `mobile/.../HistoryTest` | збереження лише успіху, порядок, порожній стан, видалення, маппінг Entity |
| `backend/tests/test_result_policy.py` | лаба 6: пороги ok/uncertain/no_result, альтернативи, незнайомі слова, вимкнення прапорцем, HTTP-відповіді |
| `mobile/.../UncertaintyTest` | лаба 6: маппер статусів і некоректних відповідей, NoResult не зберігається, вибір альтернативи зберігається, міграція полів Entity |
| `mobile/src/androidTest/.../HistoryDaoTest` | Room DAO на пристрої: порядок, видалення, очищення (`gradlew connectedDebugAndroidTest`) |

## Обов'язкові ручні сценарії

1. Коректний опис → результат.
2. Порожній опис → кнопка неактивна / повідомлення.
3. Backend зупинено → помилка «Сервер недоступний» + «Повторити»; після запуску backend повтор успішний.
4. `SHOPSORT_FORCE_AI_ERROR=true` → відповідь резервного алгоритму (`is_fallback`); додатково `SHOPSORT_FALLBACK_ENABLED=false` → повідомлення про недоступність AI і «Повторити».
5. Довідник категорій → тап по прикладу → текст у полі → класифікація.
6. Історія: два запити → обидва в списку, новіший зверху → закрити застосунок (свайп з недавніх) → відкрити → записи на місці → видалити один → перезапуск → запис не повернувся.
7. Лаба 6: «Ноутбук для навчання» → «Модель не впевнена» + кнопки альтернатив → обрати «Електроніка» → в історії «(обрано вами)»; «asdfgh qwerty» → «Не вдалося визначити категорію» + «Уточнити опис», запису в історії немає.
