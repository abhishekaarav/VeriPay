import httpx

from app.core.config import Settings
from app.dto.chat import Language


class OfflineWriter:
    async def write(self, facts: str, language: Language) -> str:
        return facts


class ModelWriter(OfflineWriter):
    def __init__(self, settings: Settings, http: httpx.AsyncClient):
        self.ollama = settings.provider == "ollama"
        self.endpoint = settings.base_url + ("/api/chat" if self.ollama else "/chat/completions")
        self.key = settings.api_key
        self.model = settings.model
        self.http = http

    async def write(self, facts: str, language: Language) -> str:
        headers = {"Authorization": f"Bearer {self.key}"} if self.key else {}
        instruction = ("Summarize only the provided VeriPay policies in "
                       + language.text("English", "Roman-script Hinglish")
                       + ". Preserve exact amounts, deadlines and restrictions. Never ask for credentials.")
        messages = [{"role": "system", "content": instruction}, {"role": "user", "content": facts}]
        try:
            reply = await self.http.post(self.endpoint, headers=headers, timeout=httpx.Timeout(8, connect=2),
                                         json={"model": self.model, "messages": messages, "stream": False})
            reply.raise_for_status()
            data = reply.json()
            message = data["message"] if self.ollama else data["choices"][0]["message"]
            result = message["content"]
            if isinstance(result, str) and 0 < len(result.strip()) <= 2500:
                return result.strip()
        except (httpx.HTTPError, ValueError, TypeError, KeyError, IndexError):
            pass
        return await super().write(facts, language)


def writer_for(settings: Settings, http: httpx.AsyncClient) -> OfflineWriter:
    if settings.provider in ("ollama", "openai", "openai-compatible") and settings.base_url:
        return ModelWriter(settings, http)
    return OfflineWriter()
