CREATE TABLE finpilot.roles (
    name VARCHAR(30) PRIMARY KEY
);

INSERT INTO finpilot.roles (name) VALUES ('USER'), ('ADMIN');

CREATE TABLE finpilot.users (
    id UUID PRIMARY KEY,
    email VARCHAR(320) NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    failed_login_attempts INTEGER NOT NULL DEFAULT 0,
    locked_until TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE finpilot.user_roles (
    user_id UUID NOT NULL REFERENCES finpilot.users (id) ON DELETE CASCADE,
    role_name VARCHAR(30) NOT NULL REFERENCES finpilot.roles (name),
    PRIMARY KEY (user_id, role_name)
);

CREATE TABLE finpilot.user_sessions (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES finpilot.users (id) ON DELETE CASCADE,
    refresh_token_hash CHAR(64) NOT NULL UNIQUE,
    expires_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX user_sessions_user_id_idx ON finpilot.user_sessions (user_id);
CREATE INDEX user_sessions_expires_at_idx ON finpilot.user_sessions (expires_at);
