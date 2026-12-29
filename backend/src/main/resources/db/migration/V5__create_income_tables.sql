CREATE TABLE finpilot.income_sources (
    id VARCHAR(30) PRIMARY KEY,
    display_name VARCHAR(50) NOT NULL UNIQUE
);

INSERT INTO finpilot.income_sources (id, display_name) VALUES
    ('SALARY', 'Salary'),
    ('FREELANCING', 'Freelancing'),
    ('BUSINESS', 'Business'),
    ('RENTAL', 'Rental'),
    ('INTEREST', 'Interest');

CREATE TABLE finpilot.income (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES finpilot.users (id) ON DELETE CASCADE,
    source_id VARCHAR(30) NOT NULL REFERENCES finpilot.income_sources (id),
    description VARCHAR(120) NOT NULL,
    amount NUMERIC(19, 2) NOT NULL,
    currency_code VARCHAR(3) NOT NULL,
    income_date DATE NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT income_amount_check CHECK (amount > 0),
    CONSTRAINT income_currency_code_check CHECK (currency_code ~ '^[A-Z]{3}$')
);

CREATE INDEX income_user_date_idx ON finpilot.income (user_id, income_date DESC);
CREATE INDEX income_user_source_date_idx ON finpilot.income (user_id, source_id, income_date);

CREATE TABLE finpilot.recurring_income (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES finpilot.users (id) ON DELETE CASCADE,
    source_id VARCHAR(30) NOT NULL REFERENCES finpilot.income_sources (id),
    description VARCHAR(120) NOT NULL,
    amount NUMERIC(19, 2) NOT NULL,
    currency_code VARCHAR(3) NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT recurring_income_amount_check CHECK (amount > 0),
    CONSTRAINT recurring_income_currency_code_check CHECK (currency_code ~ '^[A-Z]{3}$'),
    CONSTRAINT recurring_income_date_range_check CHECK (end_date IS NULL OR end_date >= start_date)
);

CREATE UNIQUE INDEX recurring_income_no_duplicate_check
    ON finpilot.recurring_income (user_id, source_id, description, start_date)
    WHERE active = TRUE;

ALTER TABLE finpilot.income
    ADD COLUMN recurring_income_id UUID REFERENCES finpilot.recurring_income (id);

CREATE UNIQUE INDEX income_recurring_occurrence_unique
    ON finpilot.income (recurring_income_id, income_date)
    WHERE recurring_income_id IS NOT NULL;

CREATE INDEX recurring_income_user_range_idx
    ON finpilot.recurring_income (user_id, start_date, end_date)
    WHERE active = TRUE;
