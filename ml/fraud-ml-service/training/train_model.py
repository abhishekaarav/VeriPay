from pathlib import Path

import joblib
import numpy as np
from sklearn.ensemble import IsolationForest

from app.core.config import FEATURES, MODEL_PATH, SEED


def synthetic_transactions(size: int = 4096) -> np.ndarray:
    rng = np.random.default_rng(SEED)
    average = rng.lognormal(6.1, 0.9, size)
    ratio = rng.lognormal(-0.1, 0.6, size)
    hours = np.arange(24)
    weights = np.where((hours >= 7) & (hours <= 22), 10, 1)
    return np.column_stack((
        np.round(average * ratio, 2), ratio, 1 + rng.poisson(0.6, size),
        rng.choice(hours, size, p=weights / weights.sum()),
        rng.binomial(1, 0.04, size), rng.binomial(1, 0.015, size),
    ))


def train(path: Path = MODEL_PATH) -> Path:
    samples = synthetic_transactions()
    model = IsolationForest(n_estimators=64, max_samples=256, contamination=0.025,
                            random_state=SEED, n_jobs=1).fit(samples)
    typical = np.median(samples, axis=0)
    typical_score = float(np.median(-model.score_samples(samples)))
    path.parent.mkdir(parents=True, exist_ok=True)
    joblib.dump((FEATURES, model, typical, typical_score), path, compress=3)
    return path


if __name__ == "__main__":
    print(train())
