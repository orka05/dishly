BEGIN;

CREATE TABLE content_reports (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    reporter_id bigint NOT NULL REFERENCES app_users,
    recipe_id bigint NOT NULL,
    recipe_title text NOT NULL,
    target_type text NOT NULL CHECK (target_type IN ('RECIPE', 'PHOTO')),
    target_ref text NOT NULL,
    reason text NOT NULL CHECK (btrim(reason) <> ''),
    created_at timestamptz NOT NULL DEFAULT now(),
    status text NOT NULL DEFAULT 'NEW' CHECK (status IN ('NEW', 'ACCEPTED', 'REJECTED', 'WITHDRAWN'))
);
-- Preserve the reported identity and title even after content removal.
CREATE INDEX content_reports_owner_idx ON content_reports (reporter_id, created_at DESC, id DESC);

COMMIT;
