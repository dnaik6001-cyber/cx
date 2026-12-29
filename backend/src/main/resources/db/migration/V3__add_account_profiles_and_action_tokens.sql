ALTER TABLE finpilot.users
    ADD COLUMN email_verified BOOLEAN NOT NULL DEFAULT FALSE;

ALTER TABLE finpilot.user_sessions
    ALTER COLUMN refresh_token_hash TYPE VARCHAR(64);

CREATE TABLE finpilot.user_profiles (
    user_id UUID PRIMARY KEY REFERENCES finpilot.users (id) ON DELETE CASCADE,
    display_name VARCHAR(100) NOT NULL,
    timezone VARCHAR(64) NOT NULL DEFAULT 'UTC',
    locale VARCHAR(20) NOT NULL DEFAULT 'en',
    email_notifications_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

INSERT INTO finpilot.user_profiles (
    user_id,
    display_name,
    timezone,
    locale,
    email_notifications_enabled,
    created_at,
    updated_at
)
SELECT
    id,
    split_part(email, '@', 1),
    'UTC',
    'en',
    TRUE,
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP
FROM finpilot.users;

CREATE TABLE finpilot.user_action_tokens (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES finpilot.users (id) ON DELETE CASCADE,
    purpose VARCHAR(32) NOT NULL,
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    expires_at TIMESTAMPTZ NOT NULL,
    consumed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT user_action_tokens_purpose_check
        CHECK (purpose IN ('EMAIL_VERIFICATION', 'PASSWORD_RESET'))
);

CREATE INDEX user_action_tokens_user_purpose_idx
    ON finpilot.user_action_tokens (user_id, purpose);
CREATE INDEX user_action_tokens_expires_at_idx
    ON finpilot.user_action_tokens (expires_at);
