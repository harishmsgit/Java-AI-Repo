from datetime import date, datetime
from decimal import Decimal
from typing import Literal

from pydantic import BaseModel, ConfigDict, Field


class PlanAccountIn(BaseModel):
    """What rpsp-plan-domain-service sends (see RpamClient.java)."""

    plan_id: str = Field(pattern=r"^PLN-[A-Z0-9]{8}$")
    employer_name: str = Field(min_length=1, max_length=200)
    plan_name: str = Field(min_length=1, max_length=200)
    plan_type: Literal["K401", "K403B", "G457B"]
    effective_date: date
    employer_match_pct: Decimal = Field(ge=0, le=100)
    vesting_schedule: Literal["IMMEDIATE", "CLIFF_3", "GRADED_6"]


class PlanAccountOut(PlanAccountIn):
    model_config = ConfigDict(from_attributes=True)

    account_status: str
    received_at: datetime
    updated_at: datetime
