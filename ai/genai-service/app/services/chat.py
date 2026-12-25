import asyncio

from app.clients.account_client import AccountClient
from app.core.identity import Identity
from app.dto.chat import Question, Reply
from app.services.context import gather
from app.services.explainer import explain
from app.services.policies import Policies


async def respond(question: Question, actor: Identity, policies: Policies, accounts: AccountClient) -> Reply:
    language = question.detected()
    text = language.text
    policy, context = await asyncio.gather(policies.answer(question.message, language),
                                           gather(question.message, actor, accounts))
    parts = [policy.text] if policy.text else []
    if context.wallet:
        balance = f"{context.wallet.currency} {context.wallet.balance:.2f}"
        parts.append(text(f"Your wallet balance is {balance}.", f"Aapka wallet balance {balance} hai."))
    if context.transactions is not None:
        if not context.transactions:
            parts.append(text("You have no recent transactions.", "Koi recent transaction nahi hai."))
        else:
            parts.append(text("Recent transactions", "Haal ki transactions"))
        for tx in context.transactions:
            direction = (text("Outgoing", "Bhejne ki payment") if tx.direction == "OUTGOING"
                         else text("Incoming", "Aane wali payment"))
            parts.append(f"{direction} INR {tx.amount:.2f} ({tx.category.lower()}) — {tx.status}")
    if context.disputes is not None:
        total = len(context.disputes)
        opened = sum(ticket.status == "OPEN" for ticket in context.disputes)
        parts.append(text(f"You have {total} disputes, {opened} open.",
                          f"Aapke {total} disputes hain, jinmein {opened} open hain."))
        parts.extend(f"{t.transaction_id} — {t.status}" for t in context.disputes[:3])
    if context.risk:
        parts.append(text("Latest outgoing payment. ", "Aakhri outgoing payment. ")
                     + explain(context.risk, language).explanation)
    if context.unavailable:
        missing = ", ".join(context.unavailable)
        parts.append(text(f"Live data unavailable for {missing}.", f"Abhi {missing} ka live data nahi mil raha hai."))
    if not parts:
        parts.append(text("I can help with your wallet, recent payments, limits, refunds, MPIN, disputes, bill splits or AutoPay.",
                          "Wallet, recent payments, limits, refunds, MPIN, disputes, bill split ya AutoPay ke baare mein poochho."))
    return Reply(language=language, answer="\n".join(parts), sources=policy.sources, context=context)
