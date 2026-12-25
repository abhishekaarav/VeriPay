import pytest
from fastapi.testclient import TestClient

from app.core.config import FEATURES
from app.dto.score import TransactionFeatures
from app.main import app
from app.models.forest import Forest
from app.services.scorer import score
from training.train_model import train

NORMAL = dict(amount=350, amount_ratio_vs_avg=1, tx_count_last_min=1,
              hour_of_day=14, is_new_device=False, is_location_jump=False)
BURST = dict(amount=80000, amount_ratio_vs_avg=120, tx_count_last_min=18,
             hour_of_day=2, is_new_device=True, is_location_jump=True)


@pytest.fixture(scope="module")
def client():
    with TestClient(app) as http:
        yield http


def test_health_and_anomaly_order(client):
    assert client.get("/health").json() == {"status": "UP"}
    normal, burst = [client.post("/api/v1/ml/score", json=data).json() for data in (NORMAL, BURST)]
    assert 0 <= normal["ml_risk_score"] < burst["ml_risk_score"] <= 100
    assert not normal["anomaly_flag"] and burst["anomaly_flag"]
    drivers = burst["top_contributing_features"]
    assert 1 <= len(drivers) <= 3 and set(drivers) <= set(FEATURES)
    assert set(drivers) & {"tx_count_last_min", "amount", "amount_ratio_vs_avg"}
    assert client.post("/api/v1/ml/score", json=BURST).json() == burst


def test_training_is_reproducible_and_artifact_reloads(tmp_path):
    sample = TransactionFeatures(**BURST)
    first, second = [Forest.load(train(tmp_path / filename)) for filename in ("one", "two")]
    assert score(sample, first) == score(sample, second)
    assert first.estimator.n_jobs == 1


@pytest.mark.parametrize("bad", [{"amount": 0}, {"tx_count_last_min": -1}, {"amount_ratio_vs_avg": -1},
                                 {"hour_of_day": 24}, {"is_location_jump": "yes"}, {"userId": "secret"}])
def test_bad_input_rejected_without_echo(client, bad):
    reply = client.post("/api/v1/ml/score", json=NORMAL | bad)
    assert reply.status_code == 400 and "secret" not in reply.text
    assert "fields" in reply.json()
