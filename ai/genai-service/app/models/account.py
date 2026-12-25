from datetime import datetime
from decimal import Decimal
from typing import Annotated, Literal
from uuid import UUID

from pydantic import BaseModel, ConfigDict, Field, PlainSerializer, model_serializer
from pydantic.alias_generators import to_camel

Money = Annotated[Decimal, PlainSerializer(float, return_type=float, when_used="json")]


class Contract(BaseModel):
    model_config = ConfigDict(alias_generator=to_camel, populate_by_name=True, allow_inf_nan=False)


class Wallet(Contract):
    balance: Money
    currency: str


class Transfer(Contract):
    id: UUID
    sender: UUID
    recipient: UUID
    amount: Money
    category: str
    status: str
    created_at: datetime


class Activity(Contract):
    transaction_id: UUID
    direction: Literal["OUTGOING", "INCOMING"]
    amount: Money
    category: str
    status: str
    created_at: datetime


class Dispute(Contract):
    transaction_id: UUID
    status: str


class Ticket(Contract):
    transfer_id: UUID
    raised_by: UUID
    status: str


class Assessment(Contract):
    transaction_id: UUID
    decision: Literal["ALLOWED", "FLAGGED", "BLOCKED"]
    score: int = Field(ge=0, le=100, strict=True)
    signals: list[str]
    review: str | None = None


class Snapshot(Contract):
    wallet: Wallet | None = None
    transactions: list[Activity] | None = None
    disputes: list[Dispute] | None = None
    risk: Assessment | None = None
    unavailable: list[str] = Field(default_factory=list)

    @model_serializer(mode="wrap")
    def omit_unrequested(self, handler):
        return {key: value for key, value in handler(self).items() if value is not None}
