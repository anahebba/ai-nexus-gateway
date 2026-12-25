-- The most money an app may spend on AI calls in one month
ALTER TABLE application
    ADD COLUMN monthly_budget_usd NUMERIC(12,6) NOT NULL DEFAULT 1.00
    CHECK (monthly_budget_usd >= 0);
