-- RPAM-SQL: database for rpam-plan-service (downstream system).
CREATE TABLE plan_account (
    plan_id            VARCHAR(12)   PRIMARY KEY,
    employer_name      VARCHAR(200)  NOT NULL,
    plan_name          VARCHAR(200)  NOT NULL,
    plan_type          VARCHAR(10)   NOT NULL,
    effective_date     DATE          NOT NULL,
    employer_match_pct NUMERIC(5, 2) NOT NULL,
    vesting_schedule   VARCHAR(10)   NOT NULL,
    account_status     VARCHAR(12)   NOT NULL DEFAULT 'OPEN',
    received_at        TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at         TIMESTAMPTZ   NOT NULL DEFAULT now()
);
