-- The AI to ask when the main one fails. Both empty = no backup
ALTER TABLE use_case_config
    ADD COLUMN backup_provider VARCHAR(30),
    ADD COLUMN backup_model    VARCHAR(100),
    ADD CONSTRAINT backup_needs_provider_and_model
        CHECK ((backup_provider IS NULL) = (backup_model IS NULL));
