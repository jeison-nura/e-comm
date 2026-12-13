CREATE TABLE identity.users (
    id            UUID         PRIMARY KEY,
    name          TEXT         NOT NULL,
    email         TEXT         NOT NULL UNIQUE,
    password_hash TEXT         NOT NULL,
    role          VARCHAR(20)  NOT NULL CHECK (role IN ('ADMIN', 'CUSTOMER')),
    active        BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMPTZ  NOT NULL,
    updated_at    TIMESTAMPTZ  NOT NULL,
    version       BIGINT       NOT NULL
);

-- Only the SHA-256 hash of each refresh token is stored.
CREATE TABLE identity.refresh_sessions (
    id                     UUID        PRIMARY KEY,
    user_id                UUID        NOT NULL REFERENCES identity.users (id) ON DELETE CASCADE,
    family_id              UUID        NOT NULL,
    token_hash             VARCHAR(64) NOT NULL UNIQUE,
    expires_at             TIMESTAMPTZ NOT NULL,
    revoked_at             TIMESTAMPTZ,
    replaced_by_session_id UUID        REFERENCES identity.refresh_sessions (id),
    created_at             TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_refresh_sessions_user ON identity.refresh_sessions (user_id);
CREATE INDEX idx_refresh_sessions_family ON identity.refresh_sessions (family_id);
