CREATE TABLE api_user (
    id            UUID         PRIMARY KEY,
    name          VARCHAR(120) NOT NULL,
    email_hash    VARCHAR(64)  NOT NULL,
    cpf_hash      VARCHAR(64),
    password_hash VARCHAR(100) NOT NULL,
    role          VARCHAR(10)  NOT NULL CHECK (role IN ('CLIENT', 'ADMIN')),
    active        BOOLEAN      NOT NULL,
    created_by    UUID,
    created_at    TIMESTAMPTZ  NOT NULL,
    CONSTRAINT uq_api_user_email_hash UNIQUE (email_hash),
    CONSTRAINT uq_api_user_cpf_hash UNIQUE (cpf_hash),
    CONSTRAINT fk_api_user_created_by FOREIGN KEY (created_by) REFERENCES api_user (id)
);

CREATE TABLE auth_session (
    id         UUID PRIMARY KEY,
    user_id    UUID NOT NULL,
    revoked_at TIMESTAMPTZ,
    CONSTRAINT fk_auth_session_user
        FOREIGN KEY (user_id) REFERENCES api_user (id) ON DELETE CASCADE
);

CREATE INDEX idx_auth_session_user_id ON auth_session (user_id);

CREATE TABLE session_token (
    id                 UUID        PRIMARY KEY,
    session_id         UUID        NOT NULL,
    refresh_token_hash VARCHAR(64) NOT NULL,
    issued_at          TIMESTAMPTZ NOT NULL,
    replaced_at        TIMESTAMPTZ,
    CONSTRAINT uq_session_token_refresh_token_hash UNIQUE (refresh_token_hash),
    CONSTRAINT fk_session_token_session
        FOREIGN KEY (session_id) REFERENCES auth_session (id) ON DELETE CASCADE
);

CREATE INDEX idx_session_token_session_id ON session_token (session_id);

CREATE TABLE login_attempt (
    user_id      UUID    PRIMARY KEY,
    failures     INTEGER NOT NULL CHECK (failures >= 0),
    locked_until TIMESTAMPTZ,
    CONSTRAINT fk_login_attempt_user
        FOREIGN KEY (user_id) REFERENCES api_user (id) ON DELETE CASCADE
);

CREATE TABLE password_reset_code (
    id        UUID        PRIMARY KEY,
    user_id   UUID        NOT NULL,
    code_hash VARCHAR(64) NOT NULL,
    issued_at TIMESTAMPTZ NOT NULL,
    used_at   TIMESTAMPTZ,
    CONSTRAINT uq_password_reset_code_code_hash UNIQUE (code_hash),
    CONSTRAINT fk_password_reset_code_user
        FOREIGN KEY (user_id) REFERENCES api_user (id) ON DELETE CASCADE
);

CREATE INDEX idx_password_reset_code_user_id ON password_reset_code (user_id);
