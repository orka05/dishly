CREATE TABLE notifications (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    recipient_id bigint NOT NULL REFERENCES app_users ON DELETE CASCADE,
    type text NOT NULL,
    message text NOT NULL CHECK (btrim(message) <> ''),
    link text,
    created_at timestamptz NOT NULL DEFAULT now(),
    is_read boolean NOT NULL DEFAULT false
);
CREATE INDEX notifications_inbox_idx ON notifications (recipient_id, created_at DESC, id DESC);

CREATE TABLE shopping_reminders (
    recipient_id bigint NOT NULL REFERENCES app_users ON DELETE CASCADE,
    list_key text NOT NULL,
    message text NOT NULL,
    link text,
    due_at timestamptz NOT NULL,
    PRIMARY KEY (recipient_id, list_key)
);
CREATE INDEX shopping_reminders_due_idx ON shopping_reminders (due_at);
