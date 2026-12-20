-- ccm-user-management owns this schema; Flyway runs at service start-up.
CREATE TABLE employer (
    employer_id VARCHAR(10)  PRIMARY KEY,                 -- EMP-XXXXXX
    legal_name  VARCHAR(200) NOT NULL,
    status      VARCHAR(10)  NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE app_user (
    user_id       VARCHAR(12)  PRIMARY KEY,               -- USR-XXXXXXXX
    okta_subject  VARCHAR(100) UNIQUE,                    -- Okta "sub", set on first sign-in
    email         VARCHAR(254) NOT NULL UNIQUE,
    first_name    VARCHAR(100) NOT NULL,
    last_name     VARCHAR(100) NOT NULL,
    role          VARCHAR(10)  NOT NULL CHECK (role IN ('TPA', 'FP', 'ASSOCIATE')),
    status        VARCHAR(20)  NOT NULL CHECK (status IN ('PENDING_ACTIVATION', 'ACTIVE', 'SUSPENDED', 'DISABLED')),
    tpa_firm_id   VARCHAR(40),
    last_login_at TIMESTAMPTZ,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- Which employers a TPA or FP may work with (associates see all).
CREATE TABLE user_employer_access (
    user_id     VARCHAR(12) NOT NULL REFERENCES app_user (user_id) ON DELETE CASCADE,
    employer_id VARCHAR(10) NOT NULL REFERENCES employer (employer_id),
    PRIMARY KEY (user_id, employer_id)
);
