from hashlib import sha256

from pydantic import ValidationError
from redis.asyncio import Redis
from redis.exceptions import RedisError

from app.dto.chat import Language, PolicyAnswer


class PolicyCache:
    def __init__(self, redis: Redis, namespace: str, ttl: int):
        self.redis = redis
        self.namespace = sha256(namespace.encode()).hexdigest()
        self.ttl = ttl

    def key(self, vector: str, language: Language) -> str:
        digest = sha256(vector.encode()).hexdigest()
        return f"veripay:faq:v2:{self.namespace}:{language}:{digest}"

    async def read(self, key: str) -> PolicyAnswer | None:
        try:
            raw = await self.redis.get(key)
            return PolicyAnswer.model_validate_json(raw) if raw else None
        except (RedisError, ValidationError):
            return None

    async def store(self, key: str, answer: PolicyAnswer) -> None:
        try:
            await self.redis.set(key, answer.model_dump_json(), ex=self.ttl)
        except RedisError:
            pass
