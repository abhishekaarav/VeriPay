from fastapi import APIRouter, Request
from starlette.concurrency import run_in_threadpool

from app.dto.score import Score, TransactionFeatures
from app.services.scorer import score

router = APIRouter()


@router.get("/health")
async def health():
    return {"status": "UP"}


@router.post("/api/v1/ml/score")
async def predict(features: TransactionFeatures, request: Request) -> Score:
    async with request.app.state.capacity:
        return await run_in_threadpool(score, features, request.app.state.model)
