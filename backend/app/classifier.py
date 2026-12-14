"""AI-компонент: класифікатор категорії товару за текстовим описом.

Модель: TF-IDF (слова 1-2 + символьні n-грами 3-5) + LogisticRegression (scikit-learn).
Навчається при старті сервера на синтетичному наборі data/products.csv (< 1 с).
"""
from __future__ import annotations

import csv
import re
from pathlib import Path

from sklearn.feature_extraction.text import TfidfVectorizer
from sklearn.linear_model import LogisticRegression
from sklearn.pipeline import FeatureUnion, Pipeline

_TOKEN_RE = re.compile(r"[\w'’-]{3,}", re.UNICODE)


def load_dataset(path: str | Path) -> tuple[list[str], list[str]]:
    texts: list[str] = []
    labels: list[str] = []
    with Path(path).open(encoding="utf-8") as fh:
        for row in csv.DictReader(fh):
            texts.append(row["text"])
            labels.append(row["category"])
    if not texts:
        raise ValueError(f"Dataset {path} is empty")
    return texts, labels


def build_pipeline() -> Pipeline:
    features = FeatureUnion([
        ("word", TfidfVectorizer(lowercase=True, ngram_range=(1, 2), sublinear_tf=True)),
        ("char", TfidfVectorizer(lowercase=True, analyzer="char_wb", ngram_range=(3, 5), sublinear_tf=True)),
    ])
    return Pipeline([
        ("features", features),
        ("clf", LogisticRegression(max_iter=2000, C=10.0)),
    ])


class ProductClassifier:
    def __init__(self, dataset_path: str | Path):
        texts, labels = load_dataset(dataset_path)
        self.pipeline = build_pipeline()
        self.pipeline.fit(texts, labels)
        self.classes: list[str] = list(self.pipeline.classes_)

    def predict_proba(self, text: str) -> dict[str, float]:
        probs = self.pipeline.predict_proba([text])[0]
        return {cls: float(p) for cls, p in zip(self.classes, probs)}

    def predict(self, text: str) -> tuple[str, float, list[str]]:
        """Повертає (категорія, confidence, ключові слова-пояснення)."""
        probs = self.predict_proba(text)
        category = max(probs, key=probs.get)
        return category, probs[category], self.keywords(text, category)

    def keywords(self, text: str, category: str, top_n: int = 3) -> list[str]:
        """Слова з опису, які самі по собі найсильніше вказують на категорію."""
        tokens = list(dict.fromkeys(t.lower() for t in _TOKEN_RE.findall(text) if not t.isdigit()))
        if not tokens:
            return []
        idx = self.classes.index(category)
        scores = self.pipeline.predict_proba(tokens)[:, idx]
        baseline = 1.0 / len(self.classes)
        ranked = sorted(zip(tokens, scores), key=lambda x: x[1], reverse=True)
        return [tok for tok, score in ranked[:top_n] if score > baseline * 2]
