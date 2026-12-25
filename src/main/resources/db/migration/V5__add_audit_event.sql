-- Who changed what, and when. Rows can only be added
CREATE TABLE audit_event (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    happened_at       TIMESTAMPTZ  NOT NULL DEFAULT now(),
    action            VARCHAR(50)  NOT NULL,
    application_name  VARCHAR(100) NOT NULL,
    changed_item      VARCHAR(100) NOT NULL,
    old_value         TEXT,
    new_value         TEXT         NOT NULL
);

CREATE FUNCTION refuse_audit_change() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    RAISE EXCEPTION 'Audit records cannot be changed or deleted';
END;
$$;

CREATE TRIGGER audit_event_is_add_only
    BEFORE UPDATE OR DELETE OR TRUNCATE ON audit_event
    FOR EACH STATEMENT EXECUTE FUNCTION refuse_audit_change();
