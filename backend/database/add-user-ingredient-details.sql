ALTER TABLE user_ingredients
    ADD COLUMN IF NOT EXISTS brand text CHECK (btrim(brand) <> ''),
    ADD COLUMN IF NOT EXISTS quantity numeric(12,3) CHECK (quantity > 0),
    ADD COLUMN IF NOT EXISTS unit_code text REFERENCES measurement_units,
    ADD COLUMN IF NOT EXISTS expires_on date;
