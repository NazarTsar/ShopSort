"""Прогін контрольних прикладів через HTTP API та запис markdown-таблиці.

Запуск (backend має бути запущений):
    python eval/evaluate.py eval/examples_lab2.json ../docs/lab2/ai-eval.md
    python eval/evaluate.py eval/examples_lab2.json out.md --url http://127.0.0.1:8000
Без --url використовується вбудований TestClient (backend запускати не потрібно).
"""
from __future__ import annotations

import argparse
import json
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


def summarize(body: dict, status: int) -> tuple[str, str]:
    """Повертає (фактичний результат, категорія або статус для порівняння)."""
    if status != 200:
        return f"HTTP {status}: {body.get('message', '')}", f"error:{status}"
    status_field = body.get("status", "ok")
    if status_field == "no_result":
        return "Немає придатного результату", "no_result"
    text = f"{body['category']} ({body['confidence']:.2f})"
    if status_field == "uncertain":
        alts = ", ".join(a["category"] for a in body.get("alternatives", []))
        text += f", невпевнено; альтернативи: {alts}"
    return text, body["category"]


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("examples")
    parser.add_argument("output")
    parser.add_argument("--url", default=None)
    parser.add_argument("--title", default="Контрольні приклади AI-функції")
    args = parser.parse_args()

    examples = json.loads(Path(args.examples).read_text(encoding="utf-8"))
    post = make_poster(args.url)

    rows = []
    correct = total_valid = 0
    for i, ex in enumerate(examples, 1):
        started = time.perf_counter()
        resp = post(ex["text"])
        elapsed = int((time.perf_counter() - started) * 1000)
        actual, key = summarize(resp.json(), resp.status_code)
        accepted = key in ex["expected"].split("|")
        if ex.get("kind", "typical") != "invalid":
            total_valid += 1
            correct += accepted
        rows.append(
            f"| {i} | {ex.get('kind', 'typical')} | {ex['text']} | {ex['expected']} | {actual} | {elapsed} | "
            f"{'✅' if accepted else '❌'} {ex.get('note', '')} |"
        )

    lines = [
        f"# {args.title}",
        "",
        f"Режим: {'HTTP ' + args.url if args.url else 'TestClient (in-process)'}. "
        f"Точність на валідних прикладах: **{correct}/{total_valid}**.",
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
