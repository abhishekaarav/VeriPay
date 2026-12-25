import re
from enum import StrEnum

from pydantic import BaseModel, ConfigDict, Field, field_validator

from app.models.account import Assessment, Snapshot


class Language(StrEnum):
    ENGLISH = "ENGLISH"
    HINGLISH = "HINGLISH"

    @classmethod
    def _missing_(cls, value):
        if isinstance(value, str):
            return cls.__members__.get(value.upper())
        return None

    def text(self, english: str, hinglish: str) -> str:
        return hinglish if self is Language.HINGLISH else english


class Question(BaseModel):
    model_config = ConfigDict(extra="forbid")
    message: str = Field(min_length=1, max_length=1000)
    language: Language | None = None

    @field_validator("message")
    @classmethod
    def nonblank(cls, message: str) -> str:
        if not message.strip():
            raise ValueError("Message cannot be blank")
        return message

    def detected(self) -> Language:
        if self.language:
            return self.language
        hindi = r"\b(kya|kab|kitn[iea]|ky[au]n?|kyu|kyun|kaise|mera|meri|mere|mujhe|maine|hai|hain|hoga|hogi|" \
                r"batao|bataiye|dikhao|paisa|paise|wapas|bhool|gaya|karu|karun|karo|hua|nahi|ka|ki|ke|aur)\b"
        return Language.HINGLISH if re.search(hindi, self.message, re.I) else Language.ENGLISH


class Source(BaseModel):
    topic: str
    snippet: str
    similarity: float


class PolicyAnswer(BaseModel):
    text: str
    sources: list[Source]


class Reply(BaseModel):
    language: Language
    answer: str
    sources: list[Source]
    context: Snapshot


class Explanation(Assessment):
    explanation: str
