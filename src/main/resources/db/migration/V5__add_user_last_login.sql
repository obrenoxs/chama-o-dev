ALTER TABLE app_user
    ADD COLUMN last_login_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP;

CREATE INDEX idx_app_user_username_lower ON app_user (lower(username));
