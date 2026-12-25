from collections import defaultdict, deque
from time import monotonic
from uuid import UUID

import httpx
from fastapi import HTTPException
from pydantic import TypeAdapter, ValidationError

from app.core.config import Settings
from app.core.identity import Identity
from app.models.account import Assessment, Ticket, Transfer, Wallet

WALLET = TypeAdapter(Wallet)
TRANSFERS = TypeAdapter(list[Transfer])
TICKETS = TypeAdapter(list[Ticket])
RISK = TypeAdapter(Assessment)


class AccountClient:
    def __init__(self, settings: Settings, http: httpx.AsyncClient):
        self.config = settings
        self.http = http
        self.failures = defaultdict(lambda: deque(maxlen=3))

    async def _get(self, url: str, identity: Identity, adapter: TypeAdapter):
        errors = self.failures[adapter]
        if len(errors) == 3 and monotonic() - errors[0] < 20:
            raise HTTPException(503, "Live information is temporarily unavailable")
        try:
            response = await self.http.get(url, headers=identity.headers(),
                                           timeout=httpx.Timeout(4, connect=2), follow_redirects=False)
            if response.status_code in (401, 403):
                raise HTTPException(response.status_code, "Access denied")
            if response.status_code == 404:
                raise HTTPException(404, "Resource not found")
            response.raise_for_status()
            value = adapter.validate_json(response.content)
            errors.clear()
            return value
        except (httpx.HTTPError, ValidationError):
            errors.append(monotonic())
            raise HTTPException(503, "Live information is temporarily unavailable") from None

    async def wallet(self, actor: Identity) -> Wallet:
        return await self._get(self.config.wallet_url + "/api/wallet", actor, WALLET)

    async def recent(self, actor: Identity) -> list[Transfer]:
        rows = await self._get(self.config.transaction_url + "/api/transactions", actor, TRANSFERS)
        return [tx for tx in rows if actor.user_id in (tx.sender, tx.recipient)][:3]

    async def tickets(self, actor: Identity) -> list[Ticket]:
        rows = await self._get(self.config.transaction_url + "/api/disputes", actor, TICKETS)
        return [ticket for ticket in rows if ticket.raised_by == actor.user_id]

    async def assessment(self, actor: Identity, tx_id: UUID) -> Assessment:
        result = await self._get(f"{self.config.fraud_url}/api/internal/risk/{tx_id}", actor, RISK)
        if result.transaction_id != tx_id:
            raise HTTPException(503, "Live information is temporarily unavailable")
        return result
