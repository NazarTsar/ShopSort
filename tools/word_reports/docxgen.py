"""Мінімальний генератор .docx за зразком оформлення (стилі, титулка, колонтитули беруться з шаблону)."""
import re
import struct
import zipfile
from pathlib import Path
from xml.sax.saxutils import escape

TEXT_W = 9350  # ширина тексту, dxa (A4, поля 30/15 мм)
EMU_PER_CM = 360000


def png_size(path):
    with open(path, "rb") as f:
        head = f.read(24)
    return struct.unpack(">II", head[16:24])


def esc(t):
    return escape(t, {'"': "&quot;"})


def run(text, bold=False, italic=False, size=None, font=None, highlight=None, sub=False):
    rpr = ""
    if font:
        rpr += f'<w:rFonts w:ascii="{font}" w:hAnsi="{font}" w:cs="{font}"/>'
    if bold:
        rpr += "<w:b/><w:bCs/>"
    if italic:
        rpr += "<w:i/><w:iCs/>"
    if highlight:
        rpr += f'<w:highlight w:val="{highlight}"/>'
    if size:
        rpr += f'<w:sz w:val="{size}"/><w:szCs w:val="{size}"/>'
    if sub:
        rpr += '<w:vertAlign w:val="subscript"/>'
    rpr = f"<w:rPr>{rpr}</w:rPr>" if rpr else ""
    return f'<w:r>{rpr}<w:t xml:space="preserve">{esc(text)}</w:t></w:r>'


def rich(text, size=None, base_bold=False, italic=False, highlight=None):
    """**жирний**, `код`, решта — звичайний текст."""
    out = []
    for part in re.split(r"(\*\*.+?\*\*|`[^`]+`)", text):
        if not part:
            continue
        if part.startswith("**"):
            out.append(run(part[2:-2], bold=True, size=size, italic=italic, highlight=highlight))
        elif part.startswith("`"):
            out.append(run(part[1:-1], size=(size or 28) - 4, font="Courier New", bold=base_bold,
                           italic=italic, highlight=highlight))
        else:
            out.append(run(part, bold=base_bold, size=size, italic=italic, highlight=highlight))
    return "".join(out)


BODY_PPR = '<w:spacing w:line="360"/><w:ind w:firstLine="709"/><w:jc w:val="both"/>'
BORDER = ('<w:tcBorders><w:top w:val="single" w:color="000000" w:sz="4"/><w:left w:val="single" w:color="000000" w:sz="4"/>'
          '<w:bottom w:val="single" w:color="000000" w:sz="4"/><w:right w:val="single" w:color="000000" w:sz="4"/></w:tcBorders>')
MARGIN = ('<w:tcMar><w:top w:type="dxa" w:w="30"/><w:left w:type="dxa" w:w="80"/><w:bottom w:type="dxa" w:w="30"/>'
          '<w:right w:type="dxa" w:w="80"/></w:tcMar>')


class Report:
    def __init__(self, template: Path, number: int, theme: str, goal: str, student: str, teacher: str,
                 discipline: str):
        self.template = template
        self.number = number
        self.parts = []
        self.tables = 0
        self.figures = 0
        self.images = []  # (rId, src path, target name)
        with zipfile.ZipFile(template) as z:
            self.doc_xml = z.read("word/document.xml").decode("utf-8")
        body = self.doc_xml[self.doc_xml.index("<w:body>") + 8:]
        paras = re.findall(r"<w:p\b.*?</w:p>|<w:p/>|<w:tbl>.*?</w:tbl>|<w:sectPr.*?</w:sectPr>", body, flags=re.S)
        self.logo = next(p for p in paras if "<w:drawing>" in p)
        self.sect = paras[-1]
        self._title_page(student, teacher, discipline)
        self._p(f'<w:pageBreakBefore/>{BODY_PPR}', run("Тема:", bold=True) + run(" " + theme))
        self._p(BODY_PPR, run("Мета:", bold=True) + run(" " + goal))

    # --- низькорівневі ---
    def _p(self, ppr, runs):
        self.parts.append(f"<w:p><w:pPr>{ppr}</w:pPr>{runs}</w:p>")

    def _title_page(self, student, teacher, discipline):
        c = '<w:jc w:val="center"/>'
        r = '<w:jc w:val="right"/>'
        self._p(f'<w:spacing w:after="120" w:line="276"/>{c}', run("Міністерство освіти і науки України", bold=True))
        self._p(f'<w:spacing w:after="480" w:line="276"/>{c}',
                run("Національний університет «Львівська політехніка»", bold=True))
        self._p(f'<w:spacing w:after="360" w:line="276"/>{r}', run("Інститут ІКТЕ", bold=True))
        self.parts.append(self.logo)
        self._p(f'<w:spacing w:after="240" w:before="720" w:line="276"/>{c}',
                run(f"Лабораторна робота №{self.number}", bold=True, size=40))
        self._p(f'<w:spacing w:line="276"/>{c}', run("з дисципліни", size=24))
        self._p(f'<w:spacing w:after="2500" w:line="276"/>{c}', run(f"«{discipline}»", size=24))
        self._p(f'<w:spacing w:line="276"/>{r}', run("Виконав:", bold=True))
        self._p(f'<w:spacing w:after="120" w:line="276"/>{r}', run(student))
        self._p(f'<w:spacing w:line="276"/>{r}', run("Викладач:", bold=True))
        self._p(f'<w:spacing w:line="276"/>{r}', run(teacher))

    # --- блоки змісту ---
    def section(self, title):
        self._p('<w:keepNext/><w:spacing w:after="120" w:before="240" w:line="360"/><w:jc w:val="center"/>',
                run(title, bold=True))

    def sub(self, title):
        self._p(f'<w:keepNext/><w:keepLines/><w:spacing w:before="120" w:line="360"/><w:ind w:firstLine="709"/>'
                f'<w:jc w:val="both"/>', rich(title, base_bold=True))

    def p(self, text):
        self._p(BODY_PPR, rich(text))

    def todo(self, text):
        """Місце, яке студент має доповнити (жовте виділення)."""
        self._p(BODY_PPR, rich(text, italic=True, highlight="yellow"))

    def bullets(self, items):
        for it in items:
            self._p('<w:pStyle w:val="ListParagraph"/><w:numPr><w:ilvl w:val="0"/><w:numId w:val="2"/></w:numPr>'
                    '<w:spacing w:line="360"/><w:jc w:val="both"/>', rich(it))

    def numbered(self, items):
        for i, it in enumerate(items, 1):
            self._p(BODY_PPR, rich(f"{i}. {it}"))

    def formula(self, text):
        self._p('<w:spacing w:after="60" w:before="60" w:line="360"/><w:jc w:val="center"/>', rich(text))

    def code(self, text):
        lines = text.strip("\n").split("\n")
        for i, ln in enumerate(lines):
            after = "120" if i == len(lines) - 1 else "0"
            before = "60" if i == 0 else "0"
            keep = "<w:keepNext/>" if i < len(lines) - 1 else ""
            self._p(f'{keep}<w:shd w:val="clear" w:color="auto" w:fill="F2F2F2"/>'
                    f'<w:spacing w:before="{before}" w:after="{after}" w:line="240"/><w:ind w:left="284" w:right="284"/>',
                    run(ln if ln else " ", font="Courier New", size=20))

    def qa(self, question, answer):
        self._p(f"<w:keepNext/>{BODY_PPR}", run(question, bold=True))
        for a in ([answer] if isinstance(answer, str) else answer):
            self.p(a)

    def table(self, caption, header, rows, widths, center=()):
        assert sum(widths) == TEXT_W, (caption, sum(widths))
        self.tables += 1
        self._p('<w:keepNext/><w:spacing w:after="60" w:before="160" w:line="276"/><w:jc w:val="right"/>',
                run(f"Таблиця {self.tables}. {caption}", italic=True))
        grid = "".join(f'<w:gridCol w:w="{w}"/>' for w in widths)
        x = [f'<w:tbl><w:tblPr><w:tblW w:type="dxa" w:w="{TEXT_W}"/><w:jc w:val="center"/><w:tblBorders>'
             '<w:top w:val="single" w:color="auto" w:sz="4"/><w:left w:val="single" w:color="auto" w:sz="4"/>'
             '<w:bottom w:val="single" w:color="auto" w:sz="4"/><w:right w:val="single" w:color="auto" w:sz="4"/>'
             '<w:insideH w:val="single" w:color="auto" w:sz="4"/><w:insideV w:val="single" w:color="auto" w:sz="4"/>'
             f'</w:tblBorders><w:tblLayout w:type="fixed"/></w:tblPr><w:tblGrid>{grid}</w:tblGrid>']

        def cell(text, w, head, jc):
            shd = '<w:shd w:fill="D9D9D9" w:color="auto" w:val="clear"/>' if head else ""
            keep = "<w:keepNext/>" if head else ""
            paras = "".join(
                f'<w:p><w:pPr>{keep}<w:jc w:val="{jc}"/></w:pPr>{rich(ln, size=24, base_bold=head)}</w:p>'
                for ln in str(text).split("\n"))
            return (f'<w:tc><w:tcPr><w:tcW w:type="dxa" w:w="{w}"/>{BORDER}{shd}{MARGIN}'
                    f'<w:vAlign w:val="center"/></w:tcPr>{paras}</w:tc>')

        x.append("<w:tr><w:trPr><w:tblHeader/></w:trPr>" +
                 "".join(cell(h, w, True, "center") for h, w in zip(header, widths)) + "</w:tr>")
        for row in rows:
            assert len(row) == len(widths), (caption, row)
            x.append("<w:tr><w:trPr><w:cantSplit/></w:trPr>" +
                     "".join(cell(v, w, False, "center" if i in center else "left")
                             for i, (v, w) in enumerate(zip(row, widths))) + "</w:tr>")
        x.append("</w:tbl>")
        self.parts.append("".join(x))
        self._p('<w:spacing w:after="60" w:line="240"/>', "")

    def figure(self, path, caption, width_cm=16.0):
        self.figures += 1
        rid = f"rId{100 + len(self.images)}"
        name = f"fig{self.number}_{self.figures}.png"
        self.images.append((rid, Path(path), name))
        w_px, h_px = png_size(path)
        cx = int(width_cm * EMU_PER_CM)
        cy = int(cx * h_px / w_px)
        xml = self.logo
        xml = re.sub(r'r:embed="[^"]+"', f'r:embed="{rid}"', xml)
        xml = re.sub(r'cx="\d+" cy="\d+"', f'cx="{cx}" cy="{cy}"', xml)
        xml = re.sub(r'<wp:docPr id="\d+"', f'<wp:docPr id="{200 + self.figures}"', xml)
        xml = re.sub(r'<pic:cNvPr id="\d+"', f'<pic:cNvPr id="{200 + self.figures}"', xml)
        xml = xml.replace("<w:pPr>", "<w:pPr><w:keepNext/>", 1)
        self.parts.append(xml)
        self._p('<w:spacing w:after="160" w:line="276"/><w:jc w:val="center"/>',
                run(f"Рисунок {self.figures} – {caption}", size=24))

    # --- збереження ---
    def save(self, out: Path, title: str):
        head = self.doc_xml[: self.doc_xml.index("<w:body>") + 8]
        doc = head + "".join(self.parts) + self.sect + "</w:body></w:document>"
        out.parent.mkdir(parents=True, exist_ok=True)
        with zipfile.ZipFile(self.template) as zin, zipfile.ZipFile(out, "w", zipfile.ZIP_DEFLATED) as zout:
            for item in zin.infolist():
                data = zin.read(item.filename)
                if item.filename == "word/document.xml":
                    data = doc.encode("utf-8")
                elif item.filename == "word/_rels/document.xml.rels" and self.images:
                    rels = data.decode("utf-8")
                    add = "".join(
                        f'<Relationship Id="{rid}" Type="http://schemas.openxmlformats.org/officeDocument/2006/'
                        f'relationships/image" Target="media/{name}"/>' for rid, _, name in self.images)
                    data = rels.replace("</Relationships>", add + "</Relationships>").encode("utf-8")
                elif item.filename == "docProps/core.xml":
                    s = data.decode("utf-8")
                    s = re.sub(r"<dc:title>.*?</dc:title>", f"<dc:title>{esc(title)}</dc:title>", s)
                    data = s.encode("utf-8")
                zout.writestr(item, data)
            for _, src, name in self.images:
                zout.write(src, f"word/media/{name}")
