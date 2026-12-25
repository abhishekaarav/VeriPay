from pydantic import BaseModel, ConfigDict, Field


class TransactionFeatures(BaseModel):
    model_config = ConfigDict(extra="forbid", strict=True, allow_inf_nan=False)

    amount: float = Field(gt=0, le=10_000_000_000)
    amount_ratio_vs_avg: float = Field(ge=0, le=1_000_000_000_000)
    tx_count_last_min: int = Field(ge=0, le=1_000_000)
    hour_of_day: int = Field(ge=0, le=23)
    is_new_device: bool
    is_location_jump: bool


class Score(BaseModel):
    ml_risk_score: int = Field(ge=0, le=100)
    anomaly_flag: bool
    top_contributing_features: list[str]
