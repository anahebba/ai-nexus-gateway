-- An auditor sees everything and changes nothing
ALTER TABLE console_user DROP CONSTRAINT console_user_role_check;
ALTER TABLE console_user ADD CONSTRAINT console_user_role_check
    CHECK (role IN ('ADMIN', 'DEVELOPER', 'VIEWER', 'AUDITOR'));

-- Who logged in, and who tried to. Nexus deletes rows after 90 days
CREATE TABLE login_event (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    happened_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    email        VARCHAR(254) NOT NULL,
    address      VARCHAR(64)  NOT NULL,
    result       VARCHAR(20)  NOT NULL CHECK (result IN ('LOGGED_IN', 'WRONG_PASSWORD', 'LOCKED'))
);
CREATE INDEX ix_login_event_time ON login_event (happened_at DESC);
