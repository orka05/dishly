BEGIN;

ALTER TABLE content_reports
    ALTER COLUMN recipe_id DROP NOT NULL,
    ADD COLUMN profile_id bigint,
    DROP CONSTRAINT content_reports_target_type_check,
    ADD CONSTRAINT content_reports_target_check CHECK (
        (target_type IN ('RECIPE', 'PHOTO') AND recipe_id IS NOT NULL AND profile_id IS NULL)
        OR (target_type = 'AVATAR' AND recipe_id IS NULL AND profile_id IS NOT NULL AND profile_id <> reporter_id)
    );
ALTER TABLE content_reports RENAME COLUMN recipe_title TO target_title;

COMMIT;
