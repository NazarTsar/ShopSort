# Лабораторна робота №4. Локальні дані мобільного застосунку

Рівень: **базовий** (обов'язковий). Підвищений рівень (офлайн-черга зі статусом «очікує») не виконувався, див. обмеження.

## Структура запису і вибір технології

Технологія: **Room 2.8.5** (SQLite) з KSP. Обрано, бо це рекомендована для Android бібліотека: вона перевіряє SQL при компіляції, підтримує `Flow` для автоматичного оновлення списку і міграції схеми (знадобляться в лабі 6). База: файл `shopsort.db` у приватній директорії застосунку (`/data/data/com.shopsort.app/databases/`), тому дані переживають закриття і перезапуск процесу.

Таблиця `history`:

| Поле | Тип | Приклад | Призначення |
|---|---|---|---|
| `id` | INTEGER PK autoincrement | 42 | локальний ідентифікатор |
| `created_at` | INTEGER (epoch ms), індекс | 2026-12-14 21:40 | час отримання результату, сортування |
| `input_text` | TEXT | «Кросівки Nike для бігу, розмір 42» | вхідні дані (≤ 500 символів) |
| `category`, `category_label` | TEXT | `footwear`, «Взуття» | результат для списку |
| `confidence` | REAL | 0.84 | впевненість моделі на момент запиту |
| `explanation`, `keywords` | TEXT | «...за словами: кросівки» | пояснення |
| `price`, `currency`, `brand`, `amount` | nullable | 3499, UAH, Nike | виділені поля |
| `status` | TEXT | `done` | стан обробки (зберігаються лише `done`) |

`input_summary` для списку не зберігається окремо: він обчислюється з `input_text` (перші 57 символів + «…»).

## Що змінено в архітектурі mobile

```mermaid
flowchart LR
    VM[ClassifyViewModel] --> UC[ClassifyProductUseCase]
    UC --> R[ClassificationRepository]
    UC -- "лише успіх" --> H[HistoryRepository interface]
    H --> RH[RoomHistoryRepository]
    RH --> DAO[HistoryDao] --> DB[(Room: shopsort.db)]
    HVM[HistoryViewModel] --> H
    HS[HistoryScreen / HistoryDetailScreen] --> HVM
```

- Операції сховища (`insert`, `observeAll`, `getById`, `deleteById`, `clear`) винесено в `HistoryDao` і `HistoryRepository`, UI з ними напряму не працює.
- **Момент запису:** у `ClassifyProductUseCase` одразу після `Result.success` від backend. Валідація, мережеві помилки, HTTP 4xx/5xx і невалідний JSON дають `Result.failure`, тому запису не створюють.
- Збій запису історії не приховує результат від користувача.
- Нові екрани: «Історія» (список новіші зверху, стан порожньої історії, «Очистити історію» з підтвердженням) і «Деталі» (вхід + повний результат, «Видалити запис» з підтвердженням). Збережений результат показується як історичний і не перераховується.
- Backend і AI не змінювалися.

## Перевірки

| Сценарій | Очікувано | Доказ | Статус |
|---|---|---|---|
| Перший запуск | «Історія порожня...» | `HistoryTest.empty history state and delete`; ручна перевірка | ✅ |
| Успішний запит | результат з'являється в історії | `successful result is saved` | ✅ |
| Два різні запити | власний вхід/результат, новіший зверху | `two requests - each has own input, newest first`; `HistoryDaoTest` (Room) | ✅ |
| Повторний запуск | записи доступні | емулятор: force-stop → запуск, записи на місці; `HistoryDaoTest` на емуляторі 1/1 | ✅ |
| Помилка backend | не зберігається | `backend error is not saved` | ✅ |
| Невалідний ввід | не зберігається | `invalid input is not saved` | ✅ |
| Видалення | запис зникає, деталі → «не знайдено» | `empty history state and delete`; `HistoryDaoTest` | ✅ |
| Попередній сценарій | лаби 2–3 працюють | `ClassifyViewModelTest`, `CategoriesViewModelTest`, `pytest` | ✅ |

Автотести mobile: 17 (з них 7 нових в `HistoryTest`). Інструментальний тест Room `HistoryDaoTest` запускається командою `.\gradlew connectedDebugAndroidTest` на запущеному емуляторі або телефоні.

Скріншоти: `docs/screenshots/lab4_history_empty.png`, `lab4_history_list.png`, `lab4_history_detail.png`, `lab4_delete_confirm.png` (зняті на емуляторі Android 17).

## Що свідомо не зберігається

| Дані | Причина |
|---|---|
| Помилки backend, тексти виключень | це не результат; технічні деталі не мають лежати на пристрої |
| Невалідні запити | результату немає |
| Адреса backend, ключі, токени | не потрібні для історії, ризик витоку |
| Час обробки на сервері | неактуальний для історичного запису |

Користувач видаляє один запис у деталях або всю історію кнопкою «Очистити історію»; також `allowBackup="false"`, тож історія не потрапляє в хмарні бекапи.

## Обмеження

- Підвищений рівень (офлайн «очікує» → «надіслати») не реалізовано.
- Пошуку і фільтрації в історії немає.
- Схема версії 1 без експорту JSON-схеми (`exportSchema = false`).
