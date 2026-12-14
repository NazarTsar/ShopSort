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
| `backend/tests/test_api.py` | health, валідний запит, порожній/відсутній/цифровий текст, контрольована 503 при збої AI |
| `backend/tests/test_categories.py` | довідник категорій: 10 категорій, приклади класифікуються у свою категорію |
| `mobile/.../ClassifyProductUseCaseTest` | валідація до мережі, trim |
| `mobile/.../ClassifyViewModelTest` | Idle→Loading→Success, retry після помилки, подвійне натискання, reset |
| `mobile/.../CategoriesViewModelTest` | завантаження довідника, помилка і повтор |
| `mobile/.../HistoryTest` | збереження лише успіху, порядок, порожній стан, видалення, маппінг Entity |
| `mobile/src/androidTest/.../HistoryDaoTest` | Room DAO на пристрої: порядок, видалення, очищення (`gradlew connectedDebugAndroidTest`) |

## Обов'язкові ручні сценарії

1. Коректний опис → результат.
2. Порожній опис → кнопка неактивна / повідомлення.
3. Backend зупинено → помилка «Сервер недоступний» + «Повторити»; після запуску backend повтор успішний.
4. `SHOPSORT_FORCE_AI_ERROR=true` → повідомлення про недоступність AI.
5. Довідник категорій → тап по прикладу → текст у полі → класифікація.
6. Історія: два запити → обидва в списку, новіший зверху → закрити застосунок (свайп з недавніх) → відкрити → записи на місці → видалити один → перезапуск → запис не повернувся.
