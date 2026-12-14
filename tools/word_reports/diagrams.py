"""Схеми архітектури ShopSort для Word-звітів (PNG, Pillow).

Запуск: python diagrams.py <вихідна папка>
"""
import math
import sys
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

FONT = "C:/Windows/Fonts/arial.ttf"
FONT_B = "C:/Windows/Fonts/arialbd.ttf"
S = 2  # масштаб для чіткості
LINK = "#1F3B66"


class Canvas:
    def __init__(self, w, h):
        self.img = Image.new("RGB", (w * S, h * S), "white")
        self.d = ImageDraw.Draw(self.img)
        self.f = ImageFont.truetype(FONT, 17 * S)
        self.fs = ImageFont.truetype(FONT, 14 * S)
        self.fb = ImageFont.truetype(FONT_B, 18 * S)

    def group(self, x, y, w, h, title, color="#EEF3FA", border="#5B7DB1"):
        self.d.rounded_rectangle([x * S, y * S, (x + w) * S, (y + h) * S], radius=14 * S, fill=color,
                                 outline=border, width=2 * S)
        self.d.text(((x + 14) * S, (y + 8) * S), title, font=self.fb, fill="#1F3B66")

    def box(self, x, y, w, h, text, fill="#FFFFFF", border="#333333", bold=False):
        self.d.rounded_rectangle([x * S, y * S, (x + w) * S, (y + h) * S], radius=8 * S, fill=fill,
                                 outline=border, width=2 * S)
        lines = text.split("\n")
        fonts = [self.fb if (bold and i == 0) else (self.fs if i > 0 else self.f) for i in range(len(lines))]
        heights = [self.d.textbbox((0, 0), ln, font=fn)[3] for ln, fn in zip(lines, fonts)]
        total = sum(heights) + (len(lines) - 1) * 4 * S
        cy = (y + h / 2) * S - total / 2
        for ln, fn, hh in zip(lines, fonts, heights):
            tw = self.d.textlength(ln, font=fn)
            assert tw <= (w - 10) * S, f"текст не вміщується: {ln!r}"
            self.d.text(((x + w / 2) * S - tw / 2, cy), ln, font=fn, fill="#111111")
            cy += hh + 4 * S
        return (x, y, w, h)

    def _seg(self, a, b, dashed, color):
        x1, y1, x2, y2 = a[0] * S, a[1] * S, b[0] * S, b[1] * S
        if not dashed:
            self.d.line([x1, y1, x2, y2], fill=color, width=2 * S)
            return
        length = math.hypot(x2 - x1, y2 - y1)
        n = max(int(length // (10 * S)), 1)
        for i in range(0, n, 2):
            s, e = i / n, min((i + 1) / n, 1)
            self.d.line([x1 + (x2 - x1) * s, y1 + (y2 - y1) * s, x1 + (x2 - x1) * e, y1 + (y2 - y1) * e],
                        fill=color, width=2 * S)

    def path(self, pts, dashed=False, color="#333333"):
        """Ламана (або відрізок) зі стрілкою на кінці."""
        for a, b in zip(pts[:-1], pts[1:]):
            self._seg(a, b, dashed, color)
        (x1, y1), (x2, y2) = pts[-2], pts[-1]
        ang = math.atan2(y2 - y1, x2 - x1)
        L = 12 * S
        tip = (x2 * S, y2 * S)
        self.d.polygon([tip, (tip[0] - L * math.cos(ang - 0.4), tip[1] - L * math.sin(ang - 0.4)),
                        (tip[0] - L * math.cos(ang + 0.4), tip[1] - L * math.sin(ang + 0.4))], fill=color)

    def arrow(self, p1, p2, dashed=False, color="#333333"):
        self.path([p1, p2], dashed, color)

    def label(self, x, y, text, color="#8A2B0A"):
        self.d.multiline_text((x * S, y * S), text, font=self.fs, fill=color, spacing=2 * S)

    def save(self, path, w_px):
        img = self.img.resize((w_px, int(self.img.height * w_px / self.img.width)), Image.LANCZOS)
        img.save(path, "PNG", dpi=(200, 200))


def bottom(b, dx=0):
    x, y, w, h = b
    return (x + w / 2 + dx, y + h)


def top(b, dx=0):
    x, y, w, h = b
    return (x + w / 2 + dx, y)


def right(b):
    x, y, w, h = b
    return (x + w, y + h / 2)


def left(b):
    x, y, w, h = b
    return (x, y + h / 2)


def concept(out):
    """Лаба 1: концептуальна архітектура."""
    c = Canvas(1200, 640)
    c.group(20, 20, 520, 600, "Android-застосунок (Kotlin, Jetpack Compose)")
    ui = c.box(140, 70, 280, 60, "Екран класифікації\nвведення опису, результат")
    vm = c.box(140, 170, 280, 60, "ViewModel\nстани Idle / Loading / Success / Error")
    uc = c.box(140, 270, 280, 60, "UseCase\nвалідація введення")
    rp = c.box(140, 370, 280, 60, "Repository\nінтерфейс джерела даних")
    db = c.box(50, 490, 220, 70, "Room (SQLite)\nісторія результатів", fill="#FFF7E0")
    api = c.box(300, 490, 210, 70, "HTTP-клієнт\nRetrofit + JSON")
    for a, b in ((ui, vm), (vm, uc), (uc, rp)):
        c.arrow(bottom(a), top(b))
    c.arrow(bottom(rp, -80), top(db), dashed=True)
    c.arrow(bottom(rp, 80), top(api))

    c.group(650, 20, 530, 600, "Backend (Python, FastAPI)", color="#EEF7EE", border="#4F8A4F")
    c.box(690, 70, 200, 50, "GET /health")
    ep = c.box(905, 70, 255, 50, "POST /api/v1/classify")
    svc = c.box(800, 190, 300, 60, "Сервіс класифікації\nвалідація, формування відповіді")
    ai = c.box(680, 330, 250, 80, "AI-компонент\nTF-IDF + LogisticRegression\n(scikit-learn)", fill="#FDECEA")
    ex = c.box(950, 330, 210, 80, "Виділення полів\nбренд, ціна, обсяг\n(регулярні вирази)")
    ds = c.box(680, 490, 250, 70, "Датасет products.csv\n(навчання при старті)", fill="#FFF7E0")
    c.arrow(bottom(ep), (1000, 190))
    c.arrow((880, 250), top(ai))
    c.arrow((1020, 250), top(ex))
    c.arrow(top(ds), bottom(ai))
    # HTTP: від клієнта вниз, по проміжку між групами вгору до endpoint
    c.path([bottom(api), (405, 590), (595, 590), (595, 140), (1030, 140), bottom(ep)], color=LINK)
    c.label(553, 300, "JSON\nпо\nHTTP", color=LINK)
    c.save(out, 1600)


def backend_layers(out):
    """Лаба 5: шарувата архітектура backend."""
    c = Canvas(1200, 700)
    c.group(20, 20, 1160, 660, "backend/app (FastAPI) після рефакторингу, варіант Б", color="#F6F8FB")
    rt = c.box(60, 80, 300, 70, "api/routes\nclassify.py, catalog.py", bold=True)
    sch = c.box(60, 200, 300, 70, "schemas/classify.py\nPydantic request / response")
    dep = c.box(420, 80, 340, 70, "api/dependencies.py\nDepends + composition root")
    cfg = c.box(820, 80, 320, 70, "core/config.py\nSettings.from_env() (SHOPSORT_*)")
    svc = c.box(420, 200, 340, 80, "services/ClassificationService\nвалідація → провайдер (таймаут)\n→ перевірка → fallback",
                bold=True, fill="#EEF7EE")
    pr = c.box(420, 340, 340, 70, "domain/interfaces.py\nCategoryProvider (Protocol)", fill="#FFF7E0", bold=True)
    sk = c.box(60, 490, 330, 80, "SklearnProvider (Real)\nTF-IDF + LogisticRegression", fill="#FDECEA")
    kw = c.box(430, 490, 320, 80, "KeywordProvider\nMock для тестів і fallback")
    fp = c.box(790, 490, 330, 80, "FailingProvider\nдемонстрація збою")
    eh = c.box(820, 200, 320, 80, "api/error_handlers.py\nDomainError → 422 / 503\n{error_code, message}")
    ex = c.box(60, 340, 300, 70, "infrastructure/extractor.py\nRegexFieldExtractor")
    c.arrow(bottom(rt), top(sch))
    c.arrow(right(rt), left(dep))
    c.label(368, 56, "Depends(get_service)")
    c.arrow(right(dep), left(cfg))
    c.arrow(bottom(dep), top(svc))
    c.arrow(bottom(svc), top(pr))
    c.arrow((500, 410), top(sk))
    c.arrow(bottom(pr), top(kw))
    c.arrow((680, 410), top(fp))
    c.arrow(right(svc), left(eh), dashed=True)
    c.label(752, 290, "DomainError")
    c.path([(420, 260), (390, 260), (390, 375), right(ex)])
    c.label(60, 610, "Суцільна стрілка — виклик / залежність; пунктир — передача помилки. "
                     "Роутер не знає про scikit-learn: модель підставляється через інтерфейс.", color="#333333")
    c.save(out, 1600)


def final(out):
    """Лаба 7: фактична архітектура фінальної версії."""
    c = Canvas(1240, 760)
    c.group(20, 20, 560, 720, "mobile/ (Kotlin, Compose)")
    sc = c.box(60, 70, 480, 60, "ClassifyScreen / CategoriesScreen / HistoryScreens")
    vm = c.box(60, 165, 480, 60, "ViewModels (StateFlow)\nIdle / Loading / Success / NoResult / Error")
    uc = c.box(60, 260, 230, 70, "ClassifyProductUseCase\nвалідація; зберігає\nok і uncertain")
    ca = c.box(310, 260, 230, 70, "ChooseAlternativeUseCase\nвибір користувача")
    rr = c.box(60, 370, 230, 70, "ClassificationRepository\n(інтерфейс)")
    hr = c.box(310, 370, 230, 70, "HistoryRepository\n(інтерфейс)")
    rem = c.box(60, 480, 230, 70, "Retrofit + mapper\nDTO → домен, AppError")
    room = c.box(310, 480, 230, 70, "Room v2 (shopsort.db)\nміграція 1→2", fill="#FFF7E0")
    c.box(60, 620, 480, 60, "AppContainer — ручний DI")
    c.arrow(bottom(sc), top(vm))
    c.arrow((175, 225), top(uc))
    c.arrow((425, 225), top(ca))
    c.arrow(bottom(uc), top(rr))
    c.arrow((250, 330), (360, 370))
    c.arrow(bottom(ca), top(hr))
    c.arrow(bottom(rr), top(rem))
    c.arrow(bottom(hr), top(room))

    c.group(660, 20, 560, 720, "backend/ (FastAPI)", color="#EEF7EE", border="#4F8A4F")
    r2 = c.box(700, 70, 480, 60, "api/routes: /health, /api/v1/classify, /api/v1/categories")
    s2 = c.box(700, 170, 480, 60, "ClassificationService", bold=True)
    pre = c.box(700, 270, 150, 70, "preprocessing\nvalidate_text")
    prv = c.box(865, 270, 150, 70, "CategoryProvider\nsklearn / fallback", fill="#FDECEA")
    pol = c.box(1030, 270, 150, 70, "ResultPolicy\nok / uncertain\n/ no_result", fill="#FFF7E0")
    ext = c.box(700, 390, 230, 60, "RegexFieldExtractor")
    eh = c.box(950, 390, 230, 60, "error_handlers\n422 / 503 / 500")
    data = c.box(815, 500, 250, 70, "data/products.csv\n(навчання при старті)", fill="#FFF7E0")
    c.box(700, 620, 480, 60, "core/config Settings ← змінні середовища SHOPSORT_*")
    c.arrow(bottom(r2), top(s2))
    c.arrow((775, 230), top(pre))
    c.arrow((940, 230), top(prv))
    c.arrow((1105, 230), top(pol))
    c.arrow(top(data), (940, 340))
    c.path([(700, 200), (682, 200), (682, 420), left(ext)])
    c.path([(1180, 200), (1200, 200), (1200, 420), right(eh)], dashed=True)
    # HTTP: від Retrofit вниз, по проміжку між групами вгору до роутера
    c.path([bottom(rem), (175, 595), (640, 595), (640, 100), left(r2)], color=LINK)
    c.label(590, 330, "HTTP\nJSON\n:8000", color=LINK)
    c.save(out, 1600)


if __name__ == "__main__":
    out = Path(sys.argv[1])
    out.mkdir(parents=True, exist_ok=True)
    concept(out / "lab1_architecture.png")
    backend_layers(out / "lab5_backend.png")
    final(out / "lab7_architecture.png")
    print("OK")
