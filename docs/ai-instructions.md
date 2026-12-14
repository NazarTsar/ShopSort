# Правила для coding agent

Проєкт: ShopSort (Android `mobile/` + FastAPI `backend/`). Перед роботою прочитай `docs/project-overview.md`, `architecture.md`, `api-contract.md`, `ai-component.md`.

1. Перед змінами прочитай документацію і перевір структуру репозиторію (`git ls-files`).
2. Спочатку поясни поточну реалізацію та запропонуй план з критеріями готовності.
3. Перелічи файли, які будуть змінені або створені.
4. Не переписуй проєкт для локальної задачі; без непов'язаного рефакторингу і перейменувань.
5. Не змінюй API-контракт без пояснення; будь-яка зміна → оновити `api-contract.md` і DTO в `mobile/.../data/remote/Dto.kt` в тому ж кроці.
6. Не додавай залежності без обґрунтування (Python → `requirements.txt` з точною версією, Android → `gradle/libs.versions.toml`).
7. Не зберігай секрети в коді, prompts або Git; конфігурація лише через env (`backend/.env.example`) або Gradle-властивості.
8. Нова поведінка → тест: backend у `backend/tests/`, mobile у `mobile/app/src/test/` (fake-репозиторії, без мережі).
9. Після кроку: `pytest -q` і `gradlew testDebugUnitTest assembleDebug` мають бути зелені.
10. Після реалізації підсумуй: змінені файли, команди перевірки, відомі ризики; онови Knowledge Base.

Заборонено: реальні персональні/фінансові дані в прикладах, показ stack trace користувачу, виклики зовнішніх AI API без погодження.
