import asyncio
import os
from contextlib import asynccontextmanager, suppress

import asyncpg
import httpx
from fastapi import FastAPI
from redis.asyncio import Redis

from app.clients.account_client import AccountClient
from app.controllers.assistant import router
from app.core.config import Settings
from app.core.discovery import register
from app.exceptions.global_exception_handler import install
from app.models.policy import catalog
from app.providers.writer import writer_for
from app.repositories.cache import PolicyCache
from app.repositories.policies import PolicyIndex
from app.services.policies import Policies


@asynccontextmanager
async def lifespan(app: FastAPI):
    config = Settings.load()
    app.state.settings = config
    policies = catalog(config)
    pool = asyncpg.create_pool(host=os.getenv("POSTGRES_HOST", "localhost"),
                               port=int(os.getenv("POSTGRES_PORT", "5432")),
                               user=os.getenv("POSTGRES_USER", "veripay"),
                               password=os.environ["POSTGRES_PASSWORD"],
                               database=os.getenv("POSTGRES_DB", "veripay"),
                               min_size=1, max_size=4, command_timeout=6)
    redis = Redis(host=os.getenv("REDIS_HOST", "localhost"), port=int(os.getenv("REDIS_PORT", "6379")),
                  password=os.environ["REDIS_PASSWORD"], socket_connect_timeout=1, socket_timeout=1)
    async with pool, redis, httpx.AsyncClient(timeout=5, trust_env=False) as http:
        index = PolicyIndex(pool)
        await index.seed(policies)
        namespace = repr((policies, config.provider, config.model, config.base_url))
        cache = PolicyCache(redis, namespace, config.ttl)
        app.state.policies = Policies(index, cache, writer_for(config, http))
        app.state.accounts = AccountClient(config, http)
        heartbeat = asyncio.create_task(register(http))
        try:
            yield
        finally:
            heartbeat.cancel()
            with suppress(asyncio.CancelledError):
                await heartbeat


app = FastAPI(title="VeriPay Assistant", lifespan=lifespan)
install(app)
app.include_router(router)
