CREATE TABLE finpilot.expense_categories (
    id VARCHAR(30) PRIMARY KEY,
    display_name VARCHAR(50) NOT NULL UNIQUE
);

INSERT INTO finpilot.expense_categories (id, display_name) VALUES
    ('HOUSING', 'Housing'),
    ('FOOD', 'Food & dining'),
    ('TRANSPORT', 'Transport'),
    ('UTILITIES', 'Utilities'),
    ('HEALTH', 'Health'),
    ('EDUCATION', 'Education'),
    ('ENTERTAINMENT', 'Entertainment'),
    ('SHOPPING', 'Shopping'),
    ('TRAVEL', 'Travel'),
    ('OTHER', 'Other');

CREATE TABLE finpilot.expense (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES finpilot.users (id) ON DELETE CASCADE,
    recurring_expense_id UUID,
    category_id VARCHAR(30) NOT NULL REFERENCES finpilot.expense_categories (id),
    description VARCHAR(120) NOT NULL,
    amount NUMERIC(19, 2) NOT NULL,
    currency_code VARCHAR(3) NOT NULL,
    expense_date DATE NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT expense_amount_check CHECK (amount > 0),
    CONSTRAINT expense_currency_code_check CHECK (currency_code ~ '^[A-Z]{3}$')
);

CREATE INDEX expense_user_date_idx ON finpilot.expense (user_id, expense_date DESC);
CREATE INDEX expense_user_category_date_idx ON finpilot.expense (user_id, category_id, expense_date);

CREATE TABLE finpilot.recurring_expense (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES finpilot.users (id) ON DELETE CASCADE,
    category_id VARCHAR(30) NOT NULL REFERENCES finpilot.expense_categories (id),
    description VARCHAR(120) NOT NULL,
    amount NUMERIC(19, 2) NOT NULL,
    currency_code VARCHAR(3) NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT recurring_expense_amount_check CHECK (amount > 0),
    CONSTRAINT recurring_expense_currency_code_check CHECK (currency_code ~ '^[A-Z]{3}$'),
    CONSTRAINT recurring_expense_date_range_check CHECK (end_date IS NULL OR end_date >= start_date)
);

ALTER TABLE finpilot.expense
    ADD CONSTRAINT expense_recurring_fk
    FOREIGN KEY (recurring_expense_id)
    REFERENCES finpilot.recurring_expense (id);

CREATE UNIQUE INDEX expense_recurring_occurrence_unique
    ON finpilot.expense (recurring_expense_id, expense_date)
    WHERE recurring_expense_id IS NOT NULL;

CREATE UNIQUE INDEX recurring_expense_no_duplicate_check
    ON finpilot.recurring_expense (user_id, category_id, description, start_date)
    WHERE active = TRUE;

CREATE INDEX recurring_expense_user_range_idx
    ON finpilot.recurring_expense (user_id, start_date, end_date)
    WHERE active = TRUE;
