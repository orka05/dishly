BEGIN;

ALTER TABLE content_reports
    ADD COLUMN decided_at timestamptz,
    ADD COLUMN decided_by bigint REFERENCES app_users,
    ADD COLUMN rejection_reason text,
    ADD COLUMN content_removed boolean NOT NULL DEFAULT false,
    ADD CONSTRAINT report_removal_check CHECK (NOT content_removed OR status = 'ACCEPTED');
CREATE INDEX content_reports_status_idx ON content_reports (status, created_at DESC);

COMMIT;
