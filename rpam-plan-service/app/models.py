from datetime import date, datetime, timezone
from decimal import Decimal

from sqlalchemy import Date, DateTime, Numeric, String
from sqlalchemy.orm import Mapped, mapped_column

from app.db import Base


def _now() -> datetime:
    return datetime.now(timezone.utc)


class PlanAccount(Base):
    """Table plan_account is created by the rpam-sql Flyway project."""

    __tablename__ = "plan_account"

    plan_id: Mapped[str] = mapped_column(String(12), primary_key=True)
    employer_name: Mapped[str] = mapped_column(String(200))
    plan_name: Mapped[str] = mapped_column(String(200))
    plan_type: Mapped[str] = mapped_column(String(10))
    effective_date: Mapped[date] = mapped_column(Date)
    employer_match_pct: Mapped[Decimal] = mapped_column(Numeric(5, 2))
    vesting_schedule: Mapped[str] = mapped_column(String(10))
    account_status: Mapped[str] = mapped_column(String(12), default="OPEN")
    received_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), default=_now)
    updated_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), default=_now, onupdate=_now)
