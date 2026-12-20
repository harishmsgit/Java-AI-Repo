CREATE TABLE plan (
    plan_id             VARCHAR(12)   PRIMARY KEY,           -- PLN-XXXXXXXX
    employer_legal_name VARCHAR(200)  NOT NULL,
    plan_name           VARCHAR(200)  NOT NULL,
    plan_type           VARCHAR(10)   NOT NULL CHECK (plan_type IN ('K401', 'K403B', 'G457B')),
    status              VARCHAR(10)   NOT NULL CHECK (status IN ('DRAFT', 'ACTIVE', 'CLOSED')),
    effective_date      DATE          NOT NULL,
    employer_match_pct  NUMERIC(5, 2) NOT NULL CHECK (employer_match_pct BETWEEN 0 AND 100),
    auto_enroll_pct     NUMERIC(5, 2)          CHECK (auto_enroll_pct BETWEEN 0 AND 100),
    vesting_schedule    VARCHAR(10)   NOT NULL CHECK (vesting_schedule IN ('IMMEDIATE', 'CLIFF_3', 'GRADED_6')),
    tpa_firm_id         VARCHAR(40),
    downstream_status   VARCHAR(10)   NOT NULL DEFAULT 'PENDING',
    created_by          VARCHAR(100)  NOT NULL,
    created_at          TIMESTAMPTZ   NOT NULL DEFAULT now()
);

CREATE INDEX plan_tpa_firm_idx ON plan (tpa_firm_id);
CREATE INDEX plan_created_at_idx ON plan (created_at DESC);
