-- Slice 5: food and supplement catalogue, daily food diary, water log.
-- foods has NO foreign key to users on purpose: catalogue rows belong to nobody, and custom foods carry a
-- plain owner_user_id that is cleaned up by code when an account is deleted.

CREATE TABLE foods (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name          VARCHAR(120) NOT NULL,
    brand         VARCHAR(80),
    kind          VARCHAR(12)  NOT NULL DEFAULT 'FOOD',
    serving_label VARCHAR(60)  NOT NULL,
    serving_grams NUMERIC(8,1),
    kcal          NUMERIC(8,1) NOT NULL,
    protein_g     NUMERIC(7,1) NOT NULL,
    carbs_g       NUMERIC(7,1) NOT NULL,
    fat_g         NUMERIC(7,1) NOT NULL,
    owner_user_id UUID,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_foods_kind CHECK (kind IN ('FOOD', 'SUPPLEMENT')),
    CONSTRAINT ck_foods_values CHECK (kcal >= 0 AND protein_g >= 0 AND carbs_g >= 0 AND fat_g >= 0)
);
CREATE INDEX idx_foods_name ON foods (lower(name));
CREATE INDEX idx_foods_owner ON foods (owner_user_id);

CREATE TABLE diary_entries (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id       UUID         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    entry_date    DATE         NOT NULL,
    meal          VARCHAR(10)  NOT NULL,
    food_id       UUID,
    food_name     VARCHAR(120) NOT NULL,
    brand         VARCHAR(80),
    kind          VARCHAR(12)  NOT NULL,
    serving_label VARCHAR(60)  NOT NULL,
    servings      NUMERIC(7,2) NOT NULL,
    kcal          NUMERIC(8,1) NOT NULL,
    protein_g     NUMERIC(7,1) NOT NULL,
    carbs_g       NUMERIC(7,1) NOT NULL,
    fat_g         NUMERIC(7,1) NOT NULL,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_diary_meal CHECK (meal IN ('BREAKFAST', 'LUNCH', 'DINNER', 'SNACK')),
    CONSTRAINT ck_diary_kind CHECK (kind IN ('FOOD', 'SUPPLEMENT')),
    CONSTRAINT ck_diary_servings CHECK (servings > 0)
);
CREATE INDEX idx_diary_user_date ON diary_entries (user_id, entry_date);

CREATE TABLE water_entries (
    id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id    UUID        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    entry_date DATE        NOT NULL,
    ml         INTEGER     NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_water_ml CHECK (ml > 0)
);
CREATE INDEX idx_water_user_date ON water_entries (user_id, entry_date);

-- Starter catalogue. Values are typical, rounded figures per serving and are estimates:
-- brands and home cooking differ, and supplement labels always win over the generic rows below.
INSERT INTO foods (name, brand, kind, serving_label, serving_grams, kcal, protein_g, carbs_g, fat_g) VALUES
('Nshima (cooked maize meal)', NULL, 'FOOD', '1 plate (250 g)', 250, 280, 6.0, 60.0, 1.5),
('Rice (cooked)', NULL, 'FOOD', '1 cup (158 g)', 158, 205, 4.3, 45.0, 0.4),
('Bread (white slice)', NULL, 'FOOD', '1 slice (30 g)', 30, 80, 3.0, 15.0, 1.0),
('Oats porridge (cooked)', NULL, 'FOOD', '1 cup (234 g)', 234, 166, 5.9, 28.0, 3.6),
('Sweet potato (boiled)', NULL, 'FOOD', '1 medium (150 g)', 150, 130, 2.4, 30.0, 0.2),
('Irish potato (boiled)', NULL, 'FOOD', '1 medium (150 g)', 150, 130, 2.8, 30.0, 0.2),
('Cassava (boiled)', NULL, 'FOOD', '100 g', 100, 160, 1.4, 38.0, 0.3),
('Chips (fried potato)', NULL, 'FOOD', '1 portion (100 g)', 100, 312, 3.4, 41.0, 15.0),
('Kapenta (dried)', NULL, 'FOOD', '30 g', 30, 100, 18.0, 0.0, 2.0),
('Fish, bream (grilled)', NULL, 'FOOD', '100 g', 100, 128, 26.0, 0.0, 2.7),
('Chicken breast (cooked)', NULL, 'FOOD', '100 g', 100, 165, 31.0, 0.0, 3.6),
('Beef (cooked)', NULL, 'FOOD', '100 g', 100, 250, 26.0, 0.0, 15.0),
('Egg (boiled)', NULL, 'FOOD', '1 large (50 g)', 50, 78, 6.3, 0.6, 5.3),
('Beans (cooked)', NULL, 'FOOD', '1 cup (170 g)', 170, 220, 14.0, 40.0, 1.0),
('Groundnuts (roasted)', NULL, 'FOOD', '30 g', 30, 175, 7.5, 5.0, 15.0),
('Peanut butter', NULL, 'FOOD', '1 tbsp (16 g)', 16, 94, 3.6, 3.2, 8.0),
('Soya chunks (dry)', NULL, 'FOOD', '30 g', 30, 100, 15.0, 9.0, 0.5),
('Rape (cooked leafy greens)', NULL, 'FOOD', '1 cup (100 g)', 100, 35, 3.0, 4.0, 1.5),
('Cabbage (cooked)', NULL, 'FOOD', '100 g', 100, 25, 1.3, 6.0, 0.1),
('Okra / delele (cooked)', NULL, 'FOOD', '100 g', 100, 33, 1.9, 7.0, 0.2),
('Tomato', NULL, 'FOOD', '1 medium (123 g)', 123, 22, 1.1, 4.8, 0.2),
('Avocado', NULL, 'FOOD', '1/2 fruit (100 g)', 100, 160, 2.0, 9.0, 15.0),
('Banana', NULL, 'FOOD', '1 medium (118 g)', 118, 105, 1.3, 27.0, 0.4),
('Orange', NULL, 'FOOD', '1 medium (130 g)', 130, 62, 1.2, 15.0, 0.2),
('Mango', NULL, 'FOOD', '1 cup (165 g)', 165, 99, 1.4, 25.0, 0.6),
('Apple', NULL, 'FOOD', '1 medium (182 g)', 182, 95, 0.5, 25.0, 0.3),
('Milk (full cream)', NULL, 'FOOD', '1 glass (250 ml)', 250, 150, 8.0, 12.0, 8.0),
('Yoghurt (plain)', NULL, 'FOOD', '1 cup (200 g)', 200, 120, 7.0, 9.0, 6.0),
('Cheese', NULL, 'FOOD', '30 g', 30, 120, 7.0, 0.5, 10.0),
('Maheu', NULL, 'FOOD', '1 glass (250 ml)', 250, 120, 2.0, 26.0, 1.0),
('Soft drink', NULL, 'FOOD', '1 can (330 ml)', 330, 139, 0.0, 35.0, 0.0),
('Cooking oil', NULL, 'FOOD', '1 tbsp (14 g)', 14, 124, 0.0, 0.0, 14.0),
('Sugar', NULL, 'FOOD', '1 tsp (4 g)', 4, 16, 0.0, 4.0, 0.0),
('Whey protein powder (generic)', NULL, 'SUPPLEMENT', '1 scoop (30 g)', 30, 120, 24.0, 3.0, 1.5),
('Casein protein powder (generic)', NULL, 'SUPPLEMENT', '1 scoop (33 g)', 33, 120, 24.0, 3.0, 1.0),
('Mass gainer (generic)', NULL, 'SUPPLEMENT', '1 serving (100 g)', 100, 380, 20.0, 70.0, 3.0),
('Creatine monohydrate (generic)', NULL, 'SUPPLEMENT', '1 serving (5 g)', 5, 0, 0.0, 0.0, 0.0),
('BCAA powder (generic)', NULL, 'SUPPLEMENT', '1 serving (8 g)', 8, 20, 5.0, 0.0, 0.0),
('Pre-workout (generic)', NULL, 'SUPPLEMENT', '1 scoop (10 g)', 10, 10, 0.0, 2.0, 0.0);