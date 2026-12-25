-- Which person may see which app. An admin is not in this list, because admins see every app
CREATE TABLE console_user_app (
    console_user_id UUID NOT NULL REFERENCES console_user(id),
    application_id  UUID NOT NULL REFERENCES application(id),
    PRIMARY KEY (console_user_id, application_id)
);

-- The email of the person who made the change. Empty for changes made with the admin key
ALTER TABLE audit_event ADD COLUMN changed_by VARCHAR(254);
-- Adding a person belongs to no app, and an email can be longer than 100 characters
ALTER TABLE audit_event ALTER COLUMN application_name DROP NOT NULL;
ALTER TABLE audit_event ALTER COLUMN changed_item TYPE VARCHAR(254);
