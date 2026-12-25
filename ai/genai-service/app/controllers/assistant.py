from typing import Annotated
from uuid import UUID

from fastapi import APIRouter, Depends, Request

from app.core.identity import Identity, authenticated
from app.dto.chat import Explanation, Language, Question, Reply
from app.services.chat import respond
from app.services.explainer import explain

router = APIRouter()
Actor = Annotated[Identity, Depends(authenticated)]


@router.get("/health")
@router.get("/actuator/health")
async def health():
    return {"status": "UP"}


@router.post("/api/v1/ai/chat")
async def chat(request: Request, question: Question, actor: Actor) -> Reply:
    state = request.app.state
    return await respond(question, actor, state.policies, state.accounts)


@router.get("/api/v1/ai/fraud-explain/{txId}")
async def fraud_explain(request: Request, txId: UUID, actor: Actor,
                        language: Language = Language.ENGLISH) -> Explanation:
    risk = await request.app.state.accounts.assessment(actor, txId)
    return explain(risk, language)
