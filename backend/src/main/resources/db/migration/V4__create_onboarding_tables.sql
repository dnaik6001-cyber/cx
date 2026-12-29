CREATE TABLE finpilot.financial_profiles (
    user_id UUID PRIMARY KEY REFERENCES finpilot.users (id) ON DELETE CASCADE,
    country_code VARCHAR(2) NOT NULL,
    monthly_income NUMERIC(19, 2) NOT NULL,
    currency_code VARCHAR(3) NOT NULL,
    dependents_count INTEGER NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT financial_profiles_country_code_check CHECK (country_code ~ '^[A-Z]{2}$'),
    CONSTRAINT financial_profiles_currency_code_check CHECK (currency_code ~ '^[A-Z]{3}$'),
    CONSTRAINT financial_profiles_monthly_income_check CHECK (monthly_income >= 0),
    CONSTRAINT financial_profiles_dependents_check CHECK (dependents_count BETWEEN 0 AND 20)
);

CREATE TABLE finpilot.employment_details (
    user_id UUID PRIMARY KEY REFERENCES finpilot.users (id) ON DELETE CASCADE,
    employment_status VARCHAR(30) NOT NULL,
    industry VARCHAR(100),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT employment_details_status_check
        CHECK (employment_status IN (
            'SALARIED', 'RETIRED', 'SELF_EMPLOYED', 'BUSINESS_OWNER',
            'FREELANCE', 'CONTRACT', 'UNEMPLOYED', 'STUDENT'
        ))
);

CREATE TABLE finpilot.financial_preferences (
    user_id UUID PRIMARY KEY REFERENCES finpilot.users (id) ON DELETE CASCADE,
    primary_goal VARCHAR(30) NOT NULL,
    monthly_summary_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT financial_preferences_goal_check
        CHECK (primary_goal IN ('SAVE', 'INVEST', 'REDUCE_DEBT', 'BUY_HOME', 'RETIREMENT', 'OTHER'))
);

CREATE TABLE finpilot.risk_profiles (
    user_id UUID PRIMARY KEY REFERENCES finpilot.users (id) ON DELETE CASCADE,
    experience_level VARCHAR(20) NOT NULL,
    risk_tolerance VARCHAR(20) NOT NULL,
    experience_score INTEGER NOT NULL,
    experience_category VARCHAR(20) NOT NULL,
    tolerance_score INTEGER NOT NULL,
    employment_stability_score INTEGER NOT NULL,
    dependents_score INTEGER NOT NULL,
    risk_score INTEGER NOT NULL,
    risk_category VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT risk_profiles_experience_level_check
        CHECK (experience_level IN ('BEGINNER', 'INTERMEDIATE', 'ADVANCED')),
    CONSTRAINT risk_profiles_tolerance_check
        CHECK (risk_tolerance IN ('LOW', 'MODERATE', 'HIGH')),
    CONSTRAINT risk_profiles_experience_category_check
        CHECK (experience_category IN ('BEGINNER', 'INTERMEDIATE', 'ADVANCED')),
    CONSTRAINT risk_profiles_risk_category_check
        CHECK (risk_category IN ('CONSERVATIVE', 'BALANCED', 'GROWTH')),
    CONSTRAINT risk_profiles_scores_check CHECK (
        experience_score BETWEEN 0 AND 100
        AND tolerance_score BETWEEN 0 AND 100
        AND employment_stability_score BETWEEN 0 AND 100
        AND dependents_score BETWEEN 0 AND 100
        AND risk_score BETWEEN 0 AND 100
    )
);
