from pathlib import Path

MODEL_PATH = Path(__file__).resolve().parents[2] / "artifacts" / "isolation_forest.joblib"
SEED = 42
FEATURES = (
    "amount", "amount_ratio_vs_avg", "tx_count_last_min",
    "hour_of_day", "is_new_device", "is_location_jump",
)
