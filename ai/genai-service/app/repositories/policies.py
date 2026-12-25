import asyncpg

from app.dto.chat import Language, Source
from app.models.policy import Policy
from app.services.embedding import embed

CREATE = """
CREATE EXTENSION IF NOT EXISTS vector WITH SCHEMA public;
CREATE SCHEMA IF NOT EXISTS genai;
CREATE TABLE IF NOT EXISTS genai.policy_chunks (
    topic varchar(40) PRIMARY KEY,
    english text NOT NULL,
    hinglish text NOT NULL,
    embedding public.vector(256) NOT NULL
);
"""
UPSERT = """
INSERT INTO genai.policy_chunks(topic, english, hinglish, embedding)
VALUES ($1, $2, $3, $4::text::public.vector)
ON CONFLICT (topic) DO UPDATE SET english=excluded.english,
    hinglish=excluded.hinglish, embedding=excluded.embedding
"""
SEARCH = """
SELECT topic, english, hinglish, 1 - (embedding <=> $1::text::public.vector) AS similarity
FROM genai.policy_chunks
WHERE 1 - (embedding <=> $1::text::public.vector) >= 0.35
ORDER BY similarity DESC, topic LIMIT 3
"""


class PolicyIndex:
    def __init__(self, pool: asyncpg.Pool):
        self.pool = pool

    async def seed(self, policies: list[Policy]):
        async with self.pool.acquire() as db, db.transaction():
            await db.execute(CREATE)
            await db.executemany(UPSERT, [(p.topic, p.english, p.hinglish, embed(p.keywords)) for p in policies])

    async def search(self, vector: str, language: Language) -> list[Source]:
        rows = await self.pool.fetch(SEARCH, vector)
        return [Source(topic=row["topic"], snippet=language.text(row["english"], row["hinglish"]),
                       similarity=row["similarity"]) for row in rows]
