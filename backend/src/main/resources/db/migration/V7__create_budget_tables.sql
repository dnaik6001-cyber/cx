CREATE TABLE finpilot.budgets (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES finpilot.users (id) ON DELETE CASCADE,
    budget_month DATE NOT NULL,
    total_limit NUMERIC(19, 2) NOT NULL,
    currency_code VARCHAR(3) NOT NULL,
    rollover_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    alert_threshold NUMERIC(5, 2) NOT NULL DEFAULT 80,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT budget_month_check CHECK (budget_month = date_trunc('month', budget_month)::date),
    CONSTRAINT budget_limit_check CHECK (total_limit > 0),
    CONSTRAINT budget_currency_check CHECK (currency_code ~ '^[A-Z]{3}$'),
    CONSTRAINT budget_threshold_check CHECK (alert_threshold BETWEEN 1 AND 100)
);

CREATE UNIQUE INDEX budgets_user_month_unique ON finpilot.budgets (user_id, budget_month);

CREATE TABLE finpilot.budget_categories (
    id UUID PRIMARY KEY,
    budget_id UUID NOT NULL REFERENCES finpilot.budgets (id) ON DELETE CASCADE,
    category_id VARCHAR(30) NOT NULL REFERENCES finpilot.expense_categories (id),
    limit_amount NUMERIC(19, 2) NOT NULL,
    rollover_amount NUMERIC(19, 2) NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT budget_category_limit_check CHECK (limit_amount >= 0),
    CONSTRAINT budget_category_rollover_check CHECK (rollover_amount >= 0)
);

CREATE UNIQUE INDEX budget_categories_budget_category_unique
    ON finpilot.budget_categories (budget_id, category_id);

CREATE TABLE finpilot.budget_alerts (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES finpilot.users (id) ON DELETE CASCADE,
    budget_id UUID NOT NULL REFERENCES finpilot.budgets (id) ON DELETE CASCADE,
    category_id VARCHAR(30),
    alert_type VARCHAR(20) NOT NULL,
    threshold_percent NUMERIC(5, 2) NOT NULL,
    spent_percent NUMERIC(5, 2) NOT NULL,
    acknowledged BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT budget_alert_type_check CHECK (alert_type IN ('OVERALL', 'CATEGORY')),
    CONSTRAINT budget_alert_category_check CHECK (
        (alert_type = 'OVERALL' AND category_id IS NULL)
        OR (alert_type = 'CATEGORY' AND category_id IS NOT NULL)
    )
);

CREATE INDEX budget_alerts_user_created_idx
    ON finpilot.budget_alerts (user_id, acknowledged, created_at DESC);
