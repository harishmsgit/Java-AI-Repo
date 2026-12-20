import os

os.environ["DATABASE_URL"] = "sqlite:///./test_rpam.db"
os.environ["AUTH_DISABLED"] = "true"

from fastapi.testclient import TestClient  # noqa: E402

from app.db import Base, engine  # noqa: E402
from app.main import app  # noqa: E402

Base.metadata.drop_all(engine)
Base.metadata.create_all(engine)
client = TestClient(app)

PLAN = {
    "plan_id": "PLN-ABCDEF12",
    "employer_name": "Acme Corp",
    "plan_name": "Acme 401(k) Plan",
    "plan_type": "K401",
    "effective_date": "2027-01-01",
    "employer_match_pct": 4,
    "vesting_schedule": "CLIFF_3",
}


def test_upsert_is_idempotent_and_readable():
    assert client.put("/api/v1/plan-accounts/PLN-ABCDEF12", json=PLAN).status_code == 200
    changed = {**PLAN, "employer_match_pct": 5}
    assert client.put("/api/v1/plan-accounts/PLN-ABCDEF12", json=changed).status_code == 200
    got = client.get("/api/v1/plan-accounts/PLN-ABCDEF12").json()
    assert got["account_status"] == "OPEN"
    assert float(got["employer_match_pct"]) == 5.0


def test_rejects_bad_input():
    assert client.put("/api/v1/plan-accounts/PLN-ABCDEF12", json={**PLAN, "plan_type": "IRA"}).status_code == 422
    assert client.put("/api/v1/plan-accounts/PLN-OTHER123", json=PLAN).status_code == 400
    assert client.get("/api/v1/plan-accounts/PLN-NOTFOUND").status_code == 404
