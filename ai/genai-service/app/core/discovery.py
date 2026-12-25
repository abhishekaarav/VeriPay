import asyncio
import logging
import os
import socket

import httpx

log = logging.getLogger(__name__)


async def register(http: httpx.AsyncClient):
    url = os.getenv("EUREKA_URL", "http://localhost:8761/eureka/").rstrip("/")
    if not url:
        return
    host = os.getenv("EUREKA_HOSTNAME", "localhost")
    address = socket.gethostbyname(host)
    app = "GENAI-SERVICE"
    identifier = f"{host}:genai-service:8085"
    base = f"http://{host}:8085"
    endpoint = f"{url}/apps/{app}"
    instance = {
        "app": app, "instanceId": identifier, "hostName": host, "ipAddr": address,
        "vipAddress": "genai-service", "status": "UP",
        "port": {"$": 8085, "@enabled": "true"},
        "securePort": {"$": 443, "@enabled": "false"},
        "homePageUrl": base + "/", "healthCheckUrl": base + "/actuator/health",
        "statusPageUrl": base + "/health",
        "dataCenterInfo": {"@class": "com.netflix.appinfo.InstanceInfo$DefaultDataCenterInfo", "name": "MyOwn"},
    }
    registered = False
    try:
        while True:
            try:
                if registered:
                    response = await http.put(f"{endpoint}/{identifier}")
                    registered = response.is_success
                if not registered:
                    response = await http.post(endpoint, json={"instance": instance})
                    response.raise_for_status()
                    registered = True
            except httpx.HTTPError:
                registered = False
                log.warning("Eureka unavailable, retrying registration")
            await asyncio.sleep(25 if registered else 5)
    finally:
        if registered:
            try:
                await http.delete(f"{endpoint}/{identifier}", timeout=2)
            except httpx.HTTPError:
                log.warning("Eureka deregistration failed")
