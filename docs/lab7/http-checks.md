# Лаба 7: HTTP-логи перевірок (2026-12-14 22:18, commit c3e8d41)

Отримано скриптом з ноутбука (127.0.0.1). Секретів у логах немає.

```
### F1 успішний сценарій (реальна модель, :8000)
POST http://127.0.0.1:8000/api/v1/classify  {"text": "Бездротові навушники Sony з шумозаглушенням, 3499 грн"}
-> HTTP 200
{"status":"ok","category":"electronics","category_label":"Електроніка","confidence":0.946,"alternatives":[],"keywords":["навушники","шумозаглушенням","бездротові"],"explanation":"Категорію «Електроніка» визначено за словами: навушники, шумозаглушенням, бездротові.","extracted":{"price":3499.0,"currency":"UAH","brand":"Sony","amount":null},"provider":"sklearn-tfidf-logreg","is_fallback":false,"processing_ms":3}

### F2 некоректні дані: порожній текст
POST http://127.0.0.1:8000/api/v1/classify  {"text": "  "}
-> HTTP 422
{"error_code":"validation_error","message":"Опис має містити від 3 до 500 символів"}

### F2 некоректні дані: лише цифри
POST http://127.0.0.1:8000/api/v1/classify  {"text": "12345"}
-> HTTP 422
{"error_code":"validation_error","message":"Опис має містити хоча б одну літеру"}

### F2 некоректне тіло запиту
POST http://127.0.0.1:8000/api/v1/classify  {"txt": "abc"}
-> HTTP 422
{"error_code":"validation_error","message":"Поле text є обов'язковим"}

### F3 backend недоступний (порт 8003, сервер не запущено)
POST http://127.0.0.1:8003/api/v1/classify  {"text": "Кава в зернах"}
-> немає з'єднання: [WinError 10061] No connection could be made because the target machine actively refused it

### F4a збій моделі, fallback (:8001, SHOPSORT_FORCE_AI_ERROR=true) [контрольований збій]
POST http://127.0.0.1:8001/api/v1/classify  {"text": "Гантелі розбірні 20 кг"}
-> HTTP 200
{"status":"ok","category":"sports","category_label":"Спорт і відпочинок","confidence":0.55,"alternatives":[],"keywords":["гантелі"],"explanation":"Категорію «Спорт і відпочинок» визначено за словами: гантелі. Відповідь резервного алгоритму (основна модель недоступна).","extracted":{"price":null,"currency":null,"brand":null,"amount":"20 кг"},"provider":"keyword-rules","is_fallback":true,"processing_ms":2}

### F4b збій моделі без fallback (:8002, + SHOPSORT_FALLBACK_ENABLED=false) [контрольований збій]
POST http://127.0.0.1:8002/api/v1/classify  {"text": "Гантелі розбірні 20 кг"}
-> HTTP 503
{"error_code":"ai_unavailable","message":"AI-компонент тимчасово недоступний, спробуйте пізніше"}

### F8 немає придатного результату
POST http://127.0.0.1:8000/api/v1/classify  {"text": "asdfgh qwerty"}
-> HTTP 200
{"status":"no_result","category":null,"category_label":null,"confidence":null,"alternatives":[],"keywords":[],"explanation":"Не вдалося визначити категорію: в описі замало знайомих моделі слів. Додайте назву товару, наприклад «смартфон», «кросівки», «шампунь».","extracted":{"price":null,"currency":null,"brand":null,"amount":null},"provider":"sklearn-tfidf-logreg","is_fallback":false,"processing_ms":4}

### F8 невпевнений результат
POST http://127.0.0.1:8000/api/v1/classify  {"text": "Ноутбук для навчання"}
-> HTTP 200
{"status":"uncertain","category":"household","category_label":"Побутова хімія","confidence":0.198,"alternatives":[{"category":"household","category_label":"Побутова хімія","confidence":0.198},{"category":"electronics","category_label":"Електроніка","confidence":0.181},{"category":"toys","category_label":"Дитячі товари та іграшки","confidence":0.127}],"keywords":[],"explanation":"Модель не впевнена. Найімовірніше: «Побутова хімія» або «Електроніка» або «Дитячі товари та іграшки». Оберіть правильну категорію.","extracted":{"price":null,"currency":null,"brand":null,"amount":null},"provider":"sklearn-tfidf-logreg","is_fallback":false,"processing_ms":4}

### F9 повтор після помилки: той самий запит на робочий сервер
POST http://127.0.0.1:8000/api/v1/classify  {"text": "Гантелі розбірні 20 кг"}
-> HTTP 200
{"status":"ok","category":"sports","category_label":"Спорт і відпочинок","confidence":0.932,"alternatives":[],"keywords":["гантелі"],"explanation":"Категорію «Спорт і відпочинок» визначено за словами: гантелі.","extracted":{"price":null,"currency":null,"brand":null,"amount":"20 кг"},"provider":"sklearn-tfidf-logreg","is_fallback":false,"processing_ms":3}

```
