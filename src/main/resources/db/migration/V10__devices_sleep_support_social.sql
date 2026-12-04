-- Slice 8: devices and steps, sleep, notification preferences, support info, social sign-in identities.

CREATE TABLE devices (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id      UUID         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    name         VARCHAR(60)  NOT NULL,
    platform     VARCHAR(10)  NOT NULL,
    is_primary   BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    last_seen_at TIMESTAMPTZ,
    CONSTRAINT ck_devices_platform CHECK (platform IN ('IOS', 'ANDROID', 'OTHER'))
);
CREATE INDEX idx_devices_user ON devices (user_id);
-- only one primary device per account counts steps
CREATE UNIQUE INDEX uq_devices_one_primary ON devices (user_id) WHERE is_primary;

CREATE TABLE step_entries (
    id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id    UUID        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    device_id  UUID        NOT NULL REFERENCES devices (id) ON DELETE CASCADE,
    entry_date DATE        NOT NULL,
    steps      INTEGER     NOT NULL CHECK (steps >= 0),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_steps_device_day UNIQUE (device_id, entry_date)
);
CREATE INDEX idx_steps_user_date ON step_entries (user_id, entry_date DESC);

CREATE TABLE sleep_entries (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id     UUID        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    bedtime     TIMESTAMPTZ NOT NULL,
    wake_time   TIMESTAMPTZ,
    wake_source VARCHAR(10),
    sleep_date  DATE,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_sleep_order CHECK (wake_time IS NULL OR wake_time > bedtime),
    CONSTRAINT ck_sleep_source CHECK (wake_source IS NULL OR wake_source IN ('MANUAL', 'INFERRED'))
);
CREATE INDEX idx_sleep_user_date ON sleep_entries (user_id, sleep_date DESC);
-- at most one sleep that has started but not ended
CREATE UNIQUE INDEX uq_sleep_one_open ON sleep_entries (user_id) WHERE wake_time IS NULL;

CREATE TABLE notification_preferences (
    user_id           UUID PRIMARY KEY REFERENCES users (id) ON DELETE CASCADE,
    bedtime_reminder  BOOLEAN     NOT NULL DEFAULT FALSE,
    bedtime_time      TIME,
    meal_reminders    BOOLEAN     NOT NULL DEFAULT FALSE,
    weekly_tips       BOOLEAN     NOT NULL DEFAULT FALSE,
    consent_given_at  TIMESTAMPTZ,
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- one row only; no foreign key to users (it belongs to the business, not to a person)
CREATE TABLE support_info (
    id         INTEGER PRIMARY KEY CHECK (id = 1),
    email      VARCHAR(254) NOT NULL,
    phone      VARCHAR(40),
    hours      VARCHAR(120),
    website    VARCHAR(200),
    updated_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);
INSERT INTO support_info (id, email, hours) VALUES (1, 'support@example.com', 'Monday to Friday, 08:00 to 17:00 (Lusaka time)');

CREATE TABLE auth_identities (
    id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id    UUID         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    provider   VARCHAR(10)  NOT NULL,
    subject    VARCHAR(255) NOT NULL,
    email      VARCHAR(254),
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_identity_provider CHECK (provider IN ('GOOGLE', 'APPLE')),
    CONSTRAINT uq_identity UNIQUE (provider, subject)
);
CREATE INDEX idx_identity_user ON auth_identities (user_id);
