# RPAM-Plan-Service (downstream system)

Python 3.13, FastAPI, SQLAlchemy 2, Postgres (RPAM-SQL). Receives plans from RPSP and keeps plan accounts.

- `PUT /api/v1/plan-accounts/{plan_id}`: idempotent upsert (safe for retries).
- `GET /api/v1/plan-accounts/{plan_id}`
- `GET /health`
- Every `/api` call needs an Okta client-credentials token with scope `rpam.write` (`app/security.py`).

```bash
python -m venv .venv && . .venv/bin/activate
pip install -r requirements-dev.txt
pytest -q
DATABASE_URL=postgresql+psycopg://rpam_app:local-only-password@localhost:5433/rpam AUTH_DISABLED=true \
  uvicorn app.main:app --port 8083
```
Env vars on EKS (secret `rpam-plan-service-secrets`): `DATABASE_URL`, `OKTA_ISSUER`, `OKTA_AUDIENCE`.
