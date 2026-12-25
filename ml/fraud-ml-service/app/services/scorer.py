from app.core.config import FEATURES
from app.dto.score import Score, TransactionFeatures
from app.models.forest import Forest


def score(features: TransactionFeatures, model: Forest) -> Score:
    raw, drivers = model.evaluate([float(getattr(features, key)) for key in FEATURES])
    cutoff = -model.estimator.offset_
    if raw <= cutoff:
        points = 60 * (raw - model.typical_score) / (cutoff - model.typical_score)
    else:
        points = 60 + 40 * (raw - cutoff) / (1.0 - cutoff) * 2
    return Score(ml_risk_score=max(0, min(100, round(points))),
                 anomaly_flag=bool(raw > cutoff), top_contributing_features=drivers)
