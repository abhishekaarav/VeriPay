import asyncio
from time import time
from unittest.mock import AsyncMock
from uuid import uuid4

import httpx
import jwt
import pytest
from fastapi import FastAPI
from fastapi.testclient import TestClient

from app.clients.account_client import AccountClient
from app.controllers.assistant import router
from app.core.identity import Identity
from app.dto.chat import PolicyAnswer
from app.exceptions.global_exception_handler import install
from app.services.context import gather

CHAT = "/api/v1/ai/chat"
EXPLAIN = "/api/v1/ai/fraud-explain/"
USER, OTHER, TX = (str(uuid4()) for _ in range(3))


def headers(config, **changes):
    claims = dict(iss="veripay", sub=USER, role="ROLE_USER", exp=int(time()) + 600, token_type="access")
    token = jwt.encode(claims | changes, config.jwt_secret, algorithm="HS256")
    return {"Authorization": "Bearer " + token, "X-User-Id": USER, "X-User-Role": "ROLE_USER"}


@pytest.fixture
def api(config):
    app = FastAPI()
    install(app)
    app.include_router(router)
    app.state.settings = config
    app.state.policies = AsyncMock()
    app.state.policies.answer.return_value = PolicyAnswer(text="Daily limit INR 5000", sources=[])
    app.state.accounts = AsyncMock()
    with TestClient(app) as client:
        yield client


def test_auth_and_validation(api, config):
    for path in ("/health", "/actuator/health"):
        assert api.get(path).json() == {"status": "UP"}
    for auth in [{}, headers(config, token_type="refresh"), headers(config, exp=0), headers(config, iss="other"),
                 {"X-User-Id": USER, "X-User-Role": "ROLE_USER"}, headers(config, role="ROLE_UNKNOWN")]:
        assert api.post(CHAT, headers=auth, json={"message": "hello"}).status_code == 401
    for spoof in [{"X-User-Id": OTHER}, {"X-User-Role": "ROLE_ADMIN"}]:
        assert api.post(CHAT, json={"message": "hello"}, headers=headers(config) | spoof).status_code == 403
    for bad in [{"message": " "}, {"message": "a" * 1001}, {"message": "balance", "userId": OTHER},
                {"message": "hello", "language": "unsupported"}]:
        assert api.post(CHAT, json=bad, headers=headers(config)).status_code == 400
    assert api.get(EXPLAIN + "invalid", headers=headers(config)).status_code == 400


def test_context_only_for_authenticated_caller(api, config):
    auth = headers(config)
    payment = dict(id=TX, sender=USER, recipient=OTHER, amount=23, category="FOOD", status="FLAGGED",
                   createdAt="2026-01-01T00:00:00Z")
    ticket = dict(transferId=TX, raisedBy=USER, status="OPEN", reason="private")
    responses = {
        "/api/wallet": {"balance": 220.50, "currency": "INR", "vpa": "private"},
        "/api/transactions": [payment, payment | {"sender": OTHER, "amount": 999}],
        "/api/disputes": [ticket, ticket | {"raisedBy": OTHER}],
        "/api/internal/risk/" + TX: dict(transactionId=TX, score=50, decision="FLAGGED", signals=["ML_ANOMALY"]),
    }

    def handler(request):
        assert all(request.headers.get(key) == value for key, value in auth.items())
        return httpx.Response(200, json=responses[request.url.path])

    api.app.state.accounts = AccountClient(config, httpx.AsyncClient(transport=httpx.MockTransport(handler)))
    reply = api.post(CHAT, headers=auth, json={"message": "Mera account summary aur limit kya hai?"})
    assert reply.status_code == 200
    body = reply.json()
    assert body["language"] == "HINGLISH" and "5000" in body["answer"] and "220.50" in body["answer"]
    assert "private" not in reply.text and OTHER not in reply.text and "Bearer" not in reply.text
    context = body["context"]
    assert context["unavailable"] == []
    assert context["wallet"]["balance"] == 220.50
    assert len(context["transactions"]) == len(context["disputes"]) == 1
    assert context["transactions"][0]["transactionId"] == TX and context["risk"]["decision"] == "FLAGGED"


@pytest.mark.parametrize("decision,score,signals,detail", [
    ("ALLOWED", 0, [], "No unusual"), ("FLAGGED", 45, ["AMOUNT_ANOMALY"], "average"),
    ("BLOCKED", 90, ["ML_ANOMALY", "LOCATION_JUMP", "NEW_DEVICE"], "simulated"),
])
def test_explanation_contract(api, config, decision, score, signals, detail):
    risk = dict(transactionId=TX, decision=decision, score=score, signals=signals, review=None)
    http = httpx.AsyncClient(transport=httpx.MockTransport(lambda req: httpx.Response(200, json=risk)))
    api.app.state.accounts = AccountClient(config, http)
    result = api.get(EXPLAIN + TX, headers=headers(config)).json()
    assert detail in result["explanation"] and f"{score}/100" in result.pop("explanation")
    assert result == risk
    assert api.get(EXPLAIN + OTHER, headers=headers(config)).status_code == 503


@pytest.mark.parametrize("status", [401, 403, 404, 503])
def test_never_invents_risk(api, config, status):
    http = httpx.AsyncClient(transport=httpx.MockTransport(lambda req: httpx.Response(status)))
    api.app.state.accounts = AccountClient(config, http)
    assert api.get(EXPLAIN + TX, headers=headers(config)).status_code == status


def test_independent_fallback_and_recovery(config):
    calls = []

    def handler(req):
        calls.append(req.url.path)
        if req.url.path == "/api/wallet" or len(calls) <= 3:
            raise httpx.ReadTimeout("offline")
        return httpx.Response(200, json=[])

    async def run():
        async with httpx.AsyncClient(transport=httpx.MockTransport(handler)) as http:
            accounts = AccountClient(config, http)
            actor = Identity(uuid4(), "ROLE_USER", "test")
            for i in range(4):
                snapshot = await gather("summary", actor, accounts)
                assert snapshot.wallet is None
                if i:
                    assert snapshot.transactions == snapshot.disputes == []
                    assert snapshot.unavailable == ["wallet"]
        assert calls.count("/api/wallet") == 3

    asyncio.run(run())
