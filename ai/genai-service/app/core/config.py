import os
from dataclasses import dataclass, field
from decimal import Decimal


@dataclass(frozen=True)
class Settings:
    jwt_secret: str = field(repr=False)
    wallet_url: str
    transaction_url: str
    fraud_url: str
    daily_limit: Decimal
    zone: str
    otp_seconds: int
    ttl: int
    provider: str
    model: str
    base_url: str
    api_key: str = field(repr=False)

    @classmethod
    def load(cls):
        secret = os.environ.get("JWT_SECRET", "")
        if len(secret.encode()) < 32:
            raise ValueError("JWT_SECRET must contain at least 32 bytes")
        ttl = int(os.getenv("GENAI_CACHE_TTL_SECONDS", "600"))
        if ttl <= 0:
            raise ValueError("Cache TTL must be positive")
        provider = os.getenv("GENAI_PROVIDER", "local").lower().replace("_", "-")
        prefix = "OLLAMA" if provider == "ollama" else "GENAI"
        default_url = "http://localhost:11434" if prefix == "OLLAMA" else ""
        return cls(secret, os.getenv("WALLET_URL", "http://localhost:8081").rstrip("/"),
                   os.getenv("TRANSACTION_URL", "http://localhost:8082").rstrip("/"),
                   os.getenv("FRAUD_URL", "http://localhost:8083").rstrip("/"),
                   Decimal(os.getenv("DAILY_LIMIT_INR", "100000.00")),
                   os.getenv("PAYMENTS_TIME_ZONE", "Asia/Kolkata"), int(os.getenv("OTP_EXPIRY_SECONDS", "300")),
                   ttl, provider, os.getenv("GENAI_MODEL", "llama3.2:1b"),
                   os.getenv(prefix + "_BASE_URL", default_url).rstrip("/"), os.getenv(prefix + "_API_KEY", ""))
