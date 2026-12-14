from fastapi.testclient import TestClient

from app.main import app

client = TestClient(app)


def test_categories_list():
    resp = client.get("/api/v1/categories")
    assert resp.status_code == 200
    body = resp.json()
    assert len(body) == 10
    assert all(item["label"] and item["examples"] for item in body)


def test_category_examples_are_classified_into_their_category():
    """Приклади з довідника мають класифікуватися у свою категорію, інакше довідник вводить в оману."""
    for item in client.get("/api/v1/categories").json():
        for example in item["examples"]:
            result = client.post("/api/v1/classify", json={"text": example}).json()
            assert result["category"] == item["code"], f"{example!r} -> {result['category']}"
