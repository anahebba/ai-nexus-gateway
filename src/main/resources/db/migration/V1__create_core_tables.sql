CREATE TABLE application (
                             id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                             name        VARCHAR(100) NOT NULL UNIQUE,
                             status      VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
                             created_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE api_key (
                         id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                         application_id  UUID        NOT NULL REFERENCES application(id),
                         key_hash        VARCHAR(64) NOT NULL UNIQUE,
                         status          VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
                         created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE use_case (
                          id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                          application_id  UUID         NOT NULL REFERENCES application(id),
                          use_case_key    VARCHAR(100) NOT NULL,
                          description     TEXT,
                          created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
                          UNIQUE (application_id, use_case_key)
);

CREATE TABLE prompt_version (
                                id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                                use_case_id      UUID        NOT NULL REFERENCES use_case(id),
                                version          INTEGER     NOT NULL,
                                system_template  TEXT,
                                user_template    TEXT        NOT NULL,
                                created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
                                UNIQUE (use_case_id, version)
);

CREATE TABLE use_case_config (
                                 id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                                 use_case_id        UUID         NOT NULL REFERENCES use_case(id),
                                 prompt_version_id  UUID         NOT NULL REFERENCES prompt_version(id),
                                 provider           VARCHAR(30)  NOT NULL,
                                 model              VARCHAR(100) NOT NULL,
                                 max_tokens         INTEGER      NOT NULL CHECK (max_tokens > 0),
                                 temperature        NUMERIC(3,2),
                                 is_active          BOOLEAN      NOT NULL DEFAULT FALSE,
                                 created_at         TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- Only one active configuration per use case
CREATE UNIQUE INDEX ux_config_one_active
    ON use_case_config (use_case_id) WHERE is_active;

CREATE TABLE model_price (
                             id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                             provider       VARCHAR(30)   NOT NULL,
                             model          VARCHAR(100)  NOT NULL,
                             input_per_1k   NUMERIC(12,8) NOT NULL,
                             output_per_1k  NUMERIC(12,8) NOT NULL,
                             valid_from     TIMESTAMPTZ   NOT NULL DEFAULT now(),
                             UNIQUE (provider, model, valid_from)
);

-- No foreign keys on purpose: logging stays independent of setup changes
CREATE TABLE execution_log (
                               id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                               application_id  UUID         NOT NULL,
                               use_case_key    VARCHAR(100) NOT NULL,
                               prompt_version  INTEGER,
                               provider        VARCHAR(30),
                               model           VARCHAR(100),
                               input_tokens    INTEGER,
                               output_tokens   INTEGER,
                               cost_usd        NUMERIC(12,6),
                               latency_ms      BIGINT,
                               status          VARCHAR(20)  NOT NULL,
                               error_message   TEXT,
                               created_at      TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX ix_execution_log_app_time
    ON execution_log (application_id, created_at DESC);