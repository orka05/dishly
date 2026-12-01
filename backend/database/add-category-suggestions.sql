BEGIN;

CREATE TABLE IF NOT EXISTS ingredient_category_suggestions (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    ingredient_id bigint NOT NULL REFERENCES ingredients ON DELETE CASCADE,
    suggested_by bigint REFERENCES app_users ON DELETE SET NULL,
    name text NOT NULL CHECK (char_length(btrim(name)) BETWEEN 1 AND 120),
    explanation text NOT NULL CHECK (btrim(explanation) <> ''),
    status text NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'ACCEPTED', 'REJECTED')),
    created_at timestamptz NOT NULL DEFAULT now(),
    reviewed_at timestamptz,
    CHECK ((status = 'PENDING') = (reviewed_at IS NULL))
);

ALTER TABLE ingredient_category_suggestions
    ADD COLUMN IF NOT EXISTS approved_name text
    CHECK (approved_name IS NULL OR (status = 'ACCEPTED' AND char_length(btrim(approved_name)) BETWEEN 1 AND 120));

COMMIT;
