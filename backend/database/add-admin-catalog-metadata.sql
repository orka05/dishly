BEGIN;

ALTER TABLE meal_types ADD COLUMN IF NOT EXISTS updated_at timestamptz;
ALTER TABLE dish_types ADD COLUMN IF NOT EXISTS updated_at timestamptz;
ALTER TABLE diet_types ADD COLUMN IF NOT EXISTS updated_at timestamptz;
ALTER TABLE preparation_types ADD COLUMN IF NOT EXISTS updated_at timestamptz;
ALTER TABLE ingredient_categories ADD COLUMN IF NOT EXISTS updated_at timestamptz;
ALTER TABLE allergens ADD COLUMN IF NOT EXISTS updated_at timestamptz;

COMMIT;
