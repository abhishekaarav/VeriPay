import pytest

from app.core.config import Settings


@pytest.fixture
def config(monkeypatch):
    monkeypatch.setenv("JWT_SECRET", "test-only-" * 5)
    monkeypatch.setenv("GENAI_PROVIDER", "local")
    monkeypatch.setenv("DAILY_LIMIT_INR", "5000")
    return Settings.load()
