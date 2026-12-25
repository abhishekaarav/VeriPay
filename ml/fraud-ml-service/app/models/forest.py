from dataclasses import dataclass
from pathlib import Path

import joblib
import numpy as np
from sklearn.ensemble import IsolationForest

from app.core.config import FEATURES, MODEL_PATH


@dataclass(frozen=True)
class Forest:
    estimator: IsolationForest
    typical: np.ndarray
    typical_score: float

    @classmethod
    def load(cls, path: Path = MODEL_PATH) -> "Forest":
        columns, estimator, typical, baseline = joblib.load(path)
        if columns != FEATURES or estimator.n_features_in_ != len(FEATURES):
            raise ValueError("Feature schema mismatch")
        return cls(estimator, typical, baseline)

    def evaluate(self, values: list[float]) -> tuple[float, list[str]]:
        variants = np.tile(np.asarray(values, dtype=float), (len(FEATURES) + 1, 1))
        np.fill_diagonal(variants[1:], self.typical)
        scores = -self.estimator.score_samples(variants)
        changes = scores[0] - scores[1:]
        drivers = [FEATURES[i] for i in np.argsort(-changes, kind="stable") if changes[i] > 1e-6]
        return float(scores[0]), drivers[:3]
