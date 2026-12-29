# FinPilot AI

Phase 0 foundation, Phase 1 login, Phase 2 account management, Phase 3 onboarding, Phase 4 income management, Expense management, and Budgeting.

## Prerequisites

- Java 17 or newer
- Maven 3.9+
- Node.js 20.19+ and npm
- Docker Desktop (for local PostgreSQL and email capture)

## Start local services

Copy `.env.example` to `.env`, replace `DB_PASSWORD`, and start PostgreSQL and Mailpit:

```powershell
Copy-Item .env.example .env
docker compose up -d postgres mailpit
```

Mailpit captures local verification and password-reset emails. Open `http://localhost:8025` to view them.

Compose reads the root `.env` file. Spring Boot does not, so set the database password and a new JWT signing secret in the backend terminal:

```powershell
$env:DB_PASSWORD = "your-local-database-password"
$env:JWT_SECRET = (node -e "process.stdout.write(require('crypto').randomBytes(32).toString('hex'))")
$env:REFRESH_COOKIE_SECURE = "false"
$env:SPRING_PROFILES_ACTIVE = "local"
$env:LOCAL_TEST_USER_ENABLED = "true"
$env:LOCAL_TEST_USER_EMAIL = "local@example.test"
$env:LOCAL_TEST_USER_PASSWORD = "choose-a-unique-password"
Set-Location backend
mvn spring-boot:run
```

The local test user is created only with the `local` profile and `LOCAL_TEST_USER_ENABLED=true`; its credentials must be provided through environment variables. Do not enable this option in production. In deployed environments, set `JWT_SECRET` to a unique random value, `REFRESH_COOKIE_SECURE=true`, and `REFRESH_COOKIE_SAME_SITE=None` when the frontend and API are hosted on separate sites. Set `FRONTEND_ORIGIN` to the exact frontend origin and configure SMTP using `SMTP_HOST`, `SMTP_PORT`, `SMTP_USERNAME`, `SMTP_PASSWORD`, `SMTP_AUTH`, `SMTP_STARTTLS`, and `MAIL_FROM`.

## Start the frontend

In another terminal:

```powershell
Set-Location frontend
npm install
npm run dev
```

Use the registration form, then open Mailpit to follow the email verification link. Password recovery uses the same local mail capture. Account settings let you update your profile and change your password. From the dashboard, open **Set up your profile** to complete the four-step onboarding form.

Onboarding stores financial profile, employment, preferences, and risk data in separate tables. Monthly income is stored as PostgreSQL `NUMERIC(19,2)` and exchanged as a decimal string to preserve cents. Profile ownership always comes from the access token.

### Approved onboarding scoring

Higher risk scores indicate greater risk capacity:

| Factor | Weight | Score mapping |
| --- | ---: | --- |
| Stated risk tolerance | 50% | Low 0, moderate 50, high 100 |
| Financial experience | 20% | Beginner 0, intermediate 50, advanced 100 |
| Employment/income stability | 15% | Unemployed/student 20; freelance/contract 40; self-employed/business owner 60; salaried/retired 100 |
| Dependents | 15% | 0 dependents 100; 1–2 dependents 60; 3+ dependents 20 |

The weighted result is rounded to the nearest integer: conservative 0–39, balanced 40–69, and growth 70–100. Experience has a separate 0–100 score (beginner 0, intermediate 50, advanced 100), with beginner 0–33, intermediate 34–66, and advanced 67–100 bands. Monthly income itself does not raise the risk score.

### Income management

Complete onboarding before adding income; entries use the currency from the financial profile. The protected `/income` page provides one-time and monthly recurring income, history, monthly totals, and charts by source and month. Amounts are stored as `NUMERIC(19,2)` and exchanged as decimal strings.

Authenticated endpoints under `/api/v1/income`:

- `GET /sources` lists supported income sources.
- `GET /overview?month=YYYY-MM` returns the selected month total, source totals, a 12-month chart, recent entries, and recurring schedules.
- `GET /history?fromMonth=YYYY-MM&toMonth=YYYY-MM` returns up to 200 entries across at most 12 months.
- `POST /one-time`, `PUT /one-time/{id}`, and `DELETE /one-time/{id}` manage one-time entries.
- `POST /recurring`, `PUT /recurring/{id}`, and `DELETE /recurring/{id}` manage monthly schedules; delete stops the schedule without removing recorded income.

Recurring income is recorded on the start date's day each month (clamped to the month's last day). Reports materialize due occurrences idempotently, and schedule changes preserve already-recorded occurrences. User ownership is always derived from the access token.

### Budgeting

The protected `/budgets` page supports monthly overall limits, category limits, rollover from unused category limits, configurable alert thresholds, and alert acknowledgements.

Authenticated endpoints under `/api/v1/budgets`:

- `GET /overview?month=YYYY-MM` returns overall and category progress.
- `PUT` creates or updates the monthly budget and category limits.
- `DELETE?month=YYYY-MM` deletes a monthly budget.
- `POST /alerts/{alertId}/acknowledge` acknowledges a threshold alert.

### Expense management

The protected `/expenses` page supports one-time and monthly recurring expenses, category totals, history, monthly charts, editing, deletion, and stopping recurring schedules. It follows the same exact-decimal and token-ownership rules as income management.

Authenticated endpoints under `/api/v1/expenses`:

- `GET /categories` lists supported expense categories.
- `GET /overview?month=YYYY-MM` returns the selected-month total, category totals, a 12-month chart, recent expenses, and recurring schedules.
- `GET /history?fromMonth=YYYY-MM&toMonth=YYYY-MM` returns up to 200 entries across at most 12 months.
- `POST /one-time`, `PUT /one-time/{id}`, and `DELETE /one-time/{id}` manage one-time expenses.
- `POST /recurring`, `PUT /recurring/{id}`, and `DELETE /recurring/{id}` manage monthly schedules; delete stops the schedule without removing recorded expenses.

## Verify

```powershell
Set-Location backend
mvn verify
```

```powershell
Set-Location frontend
npm test
npm run build
```

The API includes health check, login, registration, email verification/resend, forgot/reset/change password, refresh/logout, current-user, and profile/settings endpoints under `/api/v1`.
