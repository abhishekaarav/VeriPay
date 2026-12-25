import asyncio
import math
from dataclasses import replace
from unittest.mock import AsyncMock

import httpx
import pytest
from redis.exceptions import RedisError

from app.dto.chat import Language, PolicyAnswer, Question, Source
from app.models.policy import catalog
from app.providers.writer import OfflineWriter, writer_for
from app.repositories.cache import PolicyCache
from app.repositories.policies import PolicyIndex
from app.services.embedding import embed
from app.services.policies import Policies


def vector(text):
    return list(map(float, embed(text)[1:-1].split(",")))


@pytest.mark.parametrize("question,topic", [
    ("paise kab wapas aayenge", "refunds"), ("Daily spending limit", "daily-limit"),
    ("I forgot my m-pin", "mpin-reset"), ("Fraud ki shikayat kaise karu", "fraud-disputes"),
    ("bill ka hissa kaise baant sakte hain", "bill-splits"), ("Auto pay reminder cancel karo", "autopay"),
    ("Decline collect request", "collect"),
])
def test_vector_ranking(config, question, topic):
    query = vector(question)
    assert len(query) == 256

    def similarity(policy):
        target = vector(policy.keywords)
        dot = sum(a * b for a, b in zip(query, target))
        return dot / (math.hypot(*query) * math.hypot(*target))

    best = max(catalog(config), key=similarity)
    assert best.topic == topic and similarity(best) >= 0.35


def test_pgvector_localization_and_cache(config):
    db, redis = AsyncMock(), AsyncMock()
    db.fetch.return_value = [dict(topic="daily-limit", english="Daily limit", hinglish="Roz ki limit", similarity=0.91)]
    redis.get.return_value = None
    policies = Policies(PolicyIndex(db), PolicyCache(redis, "catalog", 600), OfflineWriter())
    question = "Mera daily limit kya hai? private-reference"
    lang = Question(message=question).detected()
    assert lang is Language.HINGLISH
    result = asyncio.run(policies.answer(question, lang))
    assert result.text == "Roz ki limit" and result.sources[0].similarity == 0.91
    sql, literal = db.fetch.await_args.args
    assert "<=>" in sql and "LIMIT 3" in sql and literal == embed(question)
    key, data = redis.set.await_args.args
    assert redis.set.await_args.kwargs["ex"] == 600
    assert "private-reference" not in key + data
    assert PolicyAnswer.model_validate_json(data) == result
    redis.get.return_value = data
    assert asyncio.run(policies.answer(question, lang)) == result
    assert db.fetch.await_count == 1
    assert not asyncio.run(policies.answer("wallet balance", lang)).sources
    assert redis.get.await_count == 2


def test_cache_failure_is_nonfatal():
    redis, index = AsyncMock(), AsyncMock()
    redis.get.side_effect = redis.set.side_effect = RedisError()
    index.search.return_value = [Source(topic="refunds", snippet="Refund policy", similarity=1)]
    service = Policies(index, PolicyCache(redis, "v1", 30), OfflineWriter())
    assert asyncio.run(service.answer("refund", Language.ENGLISH)).text == "Refund policy"


@pytest.mark.parametrize("provider", ["ollama", "openai-compatible"])
def test_model_strategy_and_failure(config, provider):
    config = replace(config, base_url="http://local", provider=provider)
    mock = AsyncMock()
    mock.post.return_value = httpx.Response(200, request=httpx.Request("POST", "http://local"),
                                           json={"message": {"content": "Hi"}, "choices": [{"message": {"content": "OK"}}]})
    writer = writer_for(config, mock)
    text = asyncio.run(writer.write("Public facts", Language.ENGLISH))
    assert text == ("Hi" if provider == "ollama" else "OK")
    assert mock.post.await_args.kwargs["json"]["messages"][1]["content"] == "Public facts"
    mock.post.side_effect = httpx.ReadTimeout("offline")
    assert asyncio.run(writer.write("Public facts", Language.ENGLISH)) == "Public facts"
