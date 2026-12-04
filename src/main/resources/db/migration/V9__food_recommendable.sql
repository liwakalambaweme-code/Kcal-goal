-- Slice 7: some catalogue foods should never be suggested as a meal (sugar, soft drink, oil, chips).
ALTER TABLE foods ADD COLUMN recommendable BOOLEAN NOT NULL DEFAULT TRUE;

UPDATE foods SET recommendable = FALSE
WHERE owner_user_id IS NULL
  AND name IN ('Soft drink', 'Sugar', 'Cooking oil', 'Chips (fried potato)');
