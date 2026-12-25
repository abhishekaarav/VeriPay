from app.dto.chat import Language, PolicyAnswer
from app.providers.writer import OfflineWriter
from app.repositories.cache import PolicyCache
from app.repositories.policies import PolicyIndex
from app.services.embedding import embed


class Policies:
    def __init__(self, index: PolicyIndex, cache: PolicyCache, writer: OfflineWriter):
        self.index = index
        self.cache = cache
        self.writer = writer

    async def answer(self, message: str, language: Language) -> PolicyAnswer:
        vector = embed(message)
        if not vector:
            return PolicyAnswer(text="", sources=[])
        key = self.cache.key(vector, language)
        cached = await self.cache.read(key)
        if cached:
            return cached
        sources = await self.index.search(vector, language)
        if not sources:
            return PolicyAnswer(text="", sources=[])
        facts = "\n".join(source.snippet for source in sources)
        answer = PolicyAnswer(text=await self.writer.write(facts, language), sources=sources)
        await self.cache.store(key, answer)
        return answer
