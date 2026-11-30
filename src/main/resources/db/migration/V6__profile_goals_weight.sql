-- Slice 4: profile, goals, weight history, weight achievements

CREATE TABLE user_profiles (
    user_id            UUID PRIMARY KEY REFERENCES users (id) ON DELETE CASCADE,
    date_of_birth      DATE,
    dob_is_estimate    BOOLEAN       NOT NULL DEFAULT FALSE,
    sex                VARCHAR(10),
    height_cm          NUMERIC(5,1),
    activity_level     VARCHAR(15),
    training_level     VARCHAR(15),
    height_unit        VARCHAR(10)   NOT NULL DEFAULT 'CM',
    weight_unit        VARCHAR(5)    NOT NULL DEFAULT 'KG',
    time_zone          VARCHAR(64)   NOT NULL DEFAULT 'Africa/Lusaka',
    onboarding_status  VARCHAR(15)   NOT NULL DEFAULT 'NOT_STARTED',
    manual_kcal_target INTEGER,
    created_at         TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at         TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT ck_profile_sex CHECK (sex IS NULL OR sex IN ('FEMALE', 'MALE', 'OTHER')),
    CONSTRAINT ck_profile_activity CHECK (activity_level IS NULL
        OR activity_level IN ('SEDENTARY', 'LIGHT', 'MODERATE', 'ACTIVE', 'VERY_ACTIVE')),
    CONSTRAINT ck_profile_training CHECK (training_level IS NULL
        OR training_level IN ('BEGINNER', 'INTERMEDIATE', 'ADVANCED')),
    CONSTRAINT ck_profile_height_unit CHECK (height_unit IN ('CM', 'IN', 'FT_IN')),
    CONSTRAINT ck_profile_weight_unit CHECK (weight_unit IN ('KG', 'LB')),
    CONSTRAINT ck_profile_onboarding CHECK (onboarding_status IN ('NOT_STARTED', 'SKIPPED', 'COMPLETED'))
);

CREATE TABLE goals (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id          UUID         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    weight_objective VARCHAR(20),
    build_muscle     BOOLEAN      NOT NULL DEFAULT FALSE,
    start_weight_kg  NUMERIC(6,2),
    target_weight_kg NUMERIC(6,2),
    weekly_rate_kg   NUMERIC(4,2),
    status           VARCHAR(15)  NOT NULL DEFAULT 'ACTIVE',
    started_at       TIMESTAMPTZ  NOT NULL DEFAULT now(),
    ended_at         TIMESTAMPTZ,
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_goals_objective CHECK (weight_objective IS NULL
        OR weight_objective IN ('LOSE_WEIGHT', 'GAIN_WEIGHT', 'MAINTAIN_WEIGHT')),
    CONSTRAINT ck_goals_status CHECK (status IN ('ACTIVE', 'ACHIEVED', 'REPLACED', 'CANCELLED')),
    CONSTRAINT ck_goals_something CHECK (weight_objective IS NOT NULL OR build_muscle)
);
-- a person has at most one ACTIVE goal; old ones stay as history
CREATE UNIQUE INDEX uq_goals_one_active ON goals (user_id) WHERE status = 'ACTIVE';
CREATE INDEX idx_goals_user ON goals (user_id);

CREATE TABLE goal_muscle_focus (
    goal_id      UUID        NOT NULL REFERENCES goals (id) ON DELETE CASCADE,
    muscle_group VARCHAR(15) NOT NULL,
    PRIMARY KEY (goal_id, muscle_group),
    CONSTRAINT ck_focus_group CHECK (muscle_group IN ('CHEST', 'BACK', 'SHOULDERS', 'ARMS', 'ABDOMINALS',
        'QUADRICEPS', 'HAMSTRINGS', 'CALVES', 'GLUTES'))
);

CREATE TABLE weight_entries (
    id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id    UUID          NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    entry_date DATE          NOT NULL,
    weight_kg  NUMERIC(6,2)  NOT NULL CHECK (weight_kg > 0),
    note       VARCHAR(200),
    source     VARCHAR(15)   NOT NULL DEFAULT 'MANUAL',
    created_at TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT uq_weight_user_date UNIQUE (user_id, entry_date),
    CONSTRAINT ck_weight_source CHECK (source IN ('MANUAL', 'SMART_SCALE', 'PROFILE'))
);

CREATE TABLE achievements (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id         UUID          NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    goal_id         UUID          NOT NULL REFERENCES goals (id) ON DELETE CASCADE,
    type            VARCHAR(20)   NOT NULL,
    milestone_kg    NUMERIC(6,2),
    weight_entry_id UUID          REFERENCES weight_entries (id) ON DELETE SET NULL,
    weight_kg       NUMERIC(6,2)  NOT NULL,
    achieved_on     DATE          NOT NULL,
    created_at      TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT ck_achievement_type CHECK (type IN ('LOSS_MILESTONE', 'GAIN_MILESTONE', 'GOAL_COMPLETED'))
);
-- each milestone is awarded once per goal
CREATE UNIQUE INDEX uq_achievements_once ON achievements (goal_id, type, COALESCE(milestone_kg, 0));
CREATE INDEX idx_achievements_user ON achievements (user_id, achieved_on DESC);