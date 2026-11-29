-- Devices registered for push notifications: one row per push token, owned by the user who registered it last.
-- Rollback: DROP TABLE flat.push_device;
CREATE TABLE flat.push_device (
    id SERIAL PRIMARY KEY,
    user_subject VARCHAR(255) NOT NULL,
    token VARCHAR(4096) NOT NULL CONSTRAINT push_device_token_unique UNIQUE,
    platform VARCHAR(255) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT now(),
    updated_at TIMESTAMP NOT NULL DEFAULT now()
);

CREATE INDEX push_device_user_subject ON flat.push_device (user_subject);
