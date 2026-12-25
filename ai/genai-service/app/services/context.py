import asyncio

from fastapi import HTTPException

from app.clients.account_client import AccountClient
from app.core.identity import Identity
from app.models.account import Activity, Dispute, Snapshot
from app.services.embedding import normalize


async def gather(message: str, actor: Identity, accounts: AccountClient) -> Snapshot:
    words = set(normalize(message).split())

    def matches(keys):
        return bool(words.intersection(keys.split()))

    summary = matches("summary overview account saaransh")
    personal = matches("my i me last recent latest show status open pending mera meri mere maine mujhe "
                       "dikhao pichla pichle pichli aakhri")
    risk = summary or matches("fraud risk blocked flagged allowed suspicious scam")
    history = matches("transactions transaction payment payments activity history transfer transfers kharcha "
                      "bheja received sent debit credit")
    calls = {}
    if summary or matches("balance wallet saldo bache bacha remaining"):
        calls["wallet"] = accounts.wallet(actor)
    if summary or history or (risk and personal):
        calls["transactions"] = accounts.recent(actor)
    if summary or (personal and matches("dispute disputes ticket tickets complaints complaint shikayat "
                                        "chargeback refund refunds")):
        calls["disputes"] = accounts.tickets(actor)

    snapshot = Snapshot()

    async def load(key, call):
        try:
            return await call
        except HTTPException as error:
            if error.status_code not in (503, 404):
                raise
            snapshot.unavailable.append(key)
            return None

    results = await asyncio.gather(*(load(key, call) for key, call in calls.items()))
    data = dict(zip(calls, results))
    snapshot.wallet = data.get("wallet")
    if (transactions := data.get("transactions")) is not None:
        snapshot.transactions = [
            Activity(transaction_id=tx.id, direction="OUTGOING" if tx.sender == actor.user_id else "INCOMING",
                     amount=tx.amount, category=tx.category, status=tx.status, created_at=tx.created_at)
            for tx in transactions
        ]
        outgoing = next((tx for tx in transactions if tx.sender == actor.user_id), None)
        if risk and outgoing:
            snapshot.risk = await load("fraud", accounts.assessment(actor, outgoing.id))
    if (tickets := data.get("disputes")) is not None:
        snapshot.disputes = [Dispute(transaction_id=t.transfer_id, status=t.status) for t in tickets]
    return snapshot
