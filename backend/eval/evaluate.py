"""Прогін контрольних прикладів через HTTP API та запис markdown-таблиці.

Запуск:
    python eval/evaluate.py eval/examples_lab6.json ../docs/lab6/eval-after.md                 # in-process TestClient
    python eval/evaluate.py eval/examples_lab6.json ../docs/lab6/eval-before.md --baseline      # поведінка до лаби 6
    python eval/evaluate.py eval/examples_lab6.json out.md --url http://127.0.0.1:8000          # запущений backend

Формат "expected" (варіанти через |):
    electronics            впевнений результат цієї категорії
    uncertain:electronics  невпевнений результат, де категорія є серед альтернатив
    uncertain:*            будь-який невпевнений результат
    no_result              немає придатного результату
    error:422              HTTP-помилка з кодом
"""
from __future__ import annotations

import argparse
import json
import os
import sys
import time
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent.parent))


def make_poster(url: str | None):
    if url:
        import httpx

        client = httpx.Client(base_url=url, timeout=10)
    else:
        from fastapi.testclient import TestClient

        from app.main import app

        client = TestClient(app)
    return lambda text: client.post("/api/v1/classify", json={"text": text})


def outcome(body: dict, status_code: int) -> tuple[str, set[str], str | None]:
    """(опис для таблиці, множина ключів для порівняння, категорія впевненого результату)."""
    if status_code != 200:
        return f"HTTP {status_code}: {body.get('message', '')}", {f"error:{status_code}"}, None
    status = body.get("status", "ok")
    if status == "no_result":
        return "немає придатного результату", {"no_result"}, None
    if status == "uncertain":
        alts = [a["category"] for a in body.get("alternatives", [])]
        text = "невпевнено: " + ", ".join(f"{a['category']} ({a['confidence']:.2f})" for a in body["alternatives"])
        return text, {f"uncertain:{a}" for a in alts} | {"uncertain:*"}, None
    return f"{body['category']} ({body['confidence']:.2f})", {body["category"]}, body["category"]


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("examples")
    parser.add_argument("output")
    parser.add_argument("--url", default=None)
    parser.add_argument("--baseline", action="store_true", help="вимкнути обробку невпевненості (версія до лаби 6)")
    parser.add_argument("--title", default="Контрольні приклади AI-функції")
    args = parser.parse_args()
    if args.baseline:
        os.environ["SHOPSORT_UNCERTAINTY_HANDLING"] = "false"

    examples = json.loads(Path(args.examples).read_text(encoding="utf-8"))
    post = make_poster(args.url)
    post("прогрів моделі")  # перший виклик навчає модель; його час не враховується

    rows = []
    accepted_valid = total_valid = confident_wrong = 0
    for i, ex in enumerate(examples, 1):
        started = time.perf_counter()
        resp = post(ex["text"])
        elapsed = int((time.perf_counter() - started) * 1000)
        actual, keys, confident_cat = outcome(resp.json(), resp.status_code)
        expected = set(ex["expected"].split("|"))
        accepted = bool(keys & expected)
        kind = ex.get("kind", "typical")
        if kind != "invalid":
            total_valid += 1
            accepted_valid += accepted
        if confident_cat is not None and confident_cat not in expected:
            confident_wrong += 1
        mark = "✅" if accepted else "❌"
        prev = " [лаба 2]" if ex.get("from_lab2") else ""
        rows.append(f"| {i} | {kind}{prev} | {ex['text']} | {ex['expected']} | {actual} | {elapsed} | {mark} {ex.get('note', '')} |")

    mode = "HTTP " + args.url if args.url else "TestClient (in-process)"
    lines = [
        f"# {args.title}",
        "",
        f"Режим: {mode}{', baseline (без обробки невпевненості)' if args.baseline else ''}.",
        "",
        f"- Прийнятних результатів на валідних прикладах (typical + edge): **{accepted_valid}/{total_valid}**",
        f"- Впевнено неправильних відповідей (status=ok, категорія не очікувана): **{confident_wrong}**",
        "",
        "| № | Тип | Вхід | Очікувано | Фактично | Час, мс | Висновок |",
        "|---|---|---|---|---|---|---|",
        *rows,
        "",
    ]
    Path(args.output).parent.mkdir(parents=True, exist_ok=True)
    Path(args.output).write_text("\n".join(lines), encoding="utf-8")
    print("\n".join(lines))


if __name__ == "__main__":
    main()
