"""Real provider: TF-IDF (слова 1-2 + символьні n-грами 3-5) + LogisticRegression (scikit-learn).

Навчається при створенні на синтетичному наборі data/products.csv (< 1 с).
Єдине місце в проєкті, яке залежить від scikit-learn.
"""
from __future__ import annotations

import asyncio
import csv
import re
from pathlib import Path

from sklearn.feature_extraction.text import TfidfVectorizer
from sklearn.linear_model import LogisticRegression
from sklearn.pipeline import FeatureUnion, Pipeline

from app.domain.models import ProviderPrediction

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


class SklearnProvider:
    name = "sklearn-tfidf-logreg"

    def __init__(self, dataset_path: str | Path):
        texts, labels = load_dataset(dataset_path)
        self.pipeline = build_pipeline()
        self.pipeline.fit(texts, labels)
        self.classes: list[str] = [str(c) for c in self.pipeline.classes_]

    async def predict(self, text: str) -> ProviderPrediction:
        # CPU-робота виконується в окремому потоці, щоб таймаут сервісу міг перервати очікування.
        return await asyncio.to_thread(self.predict_sync, text)

    def predict_sync(self, text: str) -> ProviderPrediction:
        probs = self.pipeline.predict_proba([text])[0]
        probabilities = {cls: float(p) for cls, p in zip(self.classes, probs)}
        top = max(probabilities, key=probabilities.get)
        return ProviderPrediction(probabilities, self.keywords(text, top))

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
