"""RPAM-Plan-Service: the downstream plan account system. Receives plans from RPSP and keeps them in RPAM-SQL."""

from fastapi import Depends, FastAPI, HTTPException
from sqlalchemy.orm import Session

from app.db import get_session
from app.models import PlanAccount
from app.schemas import PlanAccountIn, PlanAccountOut
from app.security import require_rpam_write

app = FastAPI(title="RPAM-Plan-Service", version="0.1.0")


@app.get("/health")
def health() -> dict:
    return {"status": "UP"}


@app.put("/api/v1/plan-accounts/{plan_id}", response_model=PlanAccountOut)
def upsert_plan_account(
    plan_id: str,
    body: PlanAccountIn,
    session: Session = Depends(get_session),
    _claims: dict = Depends(require_rpam_write),
) -> PlanAccount:
    """Idempotent: RPSP can safely send the same plan again (retries)."""
    if plan_id != body.plan_id:
        raise HTTPException(400, "plan_id in path and body must match")
    account = session.get(PlanAccount, plan_id)
    if account is None:
        account = PlanAccount(**body.model_dump())
        session.add(account)
    else:
        for field, value in body.model_dump().items():
            setattr(account, field, value)
    session.commit()
    session.refresh(account)
    return account


@app.get("/api/v1/plan-accounts/{plan_id}", response_model=PlanAccountOut)
def get_plan_account(
    plan_id: str,
    session: Session = Depends(get_session),
    _claims: dict = Depends(require_rpam_write),
) -> PlanAccount:
    account = session.get(PlanAccount, plan_id)
    if account is None:
        raise HTTPException(404, "Plan account not found")
    return account
