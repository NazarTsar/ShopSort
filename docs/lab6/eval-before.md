# Лаба 6: до змін (baseline)

Режим: TestClient (in-process), baseline (без обробки невпевненості).

- Прийнятних результатів на валідних прикладах (typical + edge): **7/10**
- Впевнено неправильних відповідей (status=ok, категорія не очікувана): **4**

| № | Тип | Вхід | Очікувано | Фактично | Час, мс | Висновок |
|---|---|---|---|---|---|---|
| 1 | typical [лаба 2] | Бездротові навушники Sony з шумозаглушенням | electronics | electronics (0.96) | 7 | ✅  |
| 2 | typical [лаба 2] | Чоловічі зимові черевики, шкіра, 43 розмір, 2899 грн | footwear | footwear (0.74) | 7 | ✅  |
| 3 | typical [лаба 2] | Кава в зернах Lavazza 1 кг | groceries | groceries (0.86) | 6 | ✅  |
| 4 | typical [лаба 2] | Дитячий конструктор LEGO City | toys | toys (0.87) | 6 | ✅  |
| 5 | typical | Порошок для прання 4.5 кг | household | household (0.90) | 7 | ✅  |
| 6 | typical | Гантелі розбірні 20 кг | sports | sports (0.93) | 6 | ✅  |
| 7 | edge [лаба 2] | Ноутбук для навчання | electronics|uncertain:electronics | household (0.20) | 5 | ❌ коротке формулювання зі службовим словом |
| 8 | edge | Крем від зморшок нічний | beauty|uncertain:beauty | beauty (0.43) | 6 | ✅ назви немає в шаблонах датасету |
| 9 | edge | Шини зимові R16 | no_result|uncertain:* | footwear (0.57) | 5 | ❌ категорія не підтримується (авто) |
| 10 | edge | Пилосос робот | no_result|uncertain:* | footwear (0.16) | 6 | ❌ незнайомий моделі товар |
| 11 | invalid | asdfgh qwerty | no_result|error:422 | electronics (0.19) | 5 | ❌ беззмістовний текст |
| 12 | invalid | 12345 | error:422 | HTTP 422: Опис має містити хоча б одну літеру | 2 | ✅ без літер |
