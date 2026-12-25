import asyncio
from contextlib import asynccontextmanager

from fastapi import FastAPI

from app.controllers.scoring import router
from app.core.config import MODEL_PATH
from app.exceptions.global_exception_handler import install
from app.models.forest import Forest
from training.train_model import train


@asynccontextmanager
async def lifespan(app: FastAPI):
    if not MODEL_PATH.exists():
        train(MODEL_PATH)
    app.state.model = Forest.load(MODEL_PATH)
    app.state.capacity = asyncio.Semaphore(2)
    yield


app = FastAPI(title="VeriPay Fraud ML", lifespan=lifespan)
install(app)
app.include_router(router)
