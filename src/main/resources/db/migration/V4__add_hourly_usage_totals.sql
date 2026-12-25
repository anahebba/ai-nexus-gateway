-- One row for each hour, app and use case
CREATE TABLE hourly_usage_total (
    hour_start      TIMESTAMPTZ   NOT NULL,
    application_id  UUID          NOT NULL,
    use_case_key    VARCHAR(100)  NOT NULL,
    calls           BIGINT        NOT NULL,
    failed_calls    BIGINT        NOT NULL,
    cost_usd        NUMERIC(14,6) NOT NULL,
    PRIMARY KEY (hour_start, application_id, use_case_key)
);

-- The calls that are already in the totals, so a repeated event is not counted twice
CREATE TABLE counted_call (
    event_id    UUID        PRIMARY KEY,
    counted_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);
