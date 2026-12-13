CREATE TABLE notifications (
    id UUID PRIMARY KEY,

    recipient_id UUID NOT NULL,

    type VARCHAR(255) NOT NULL,

    project_id UUID NOT NULL,
    subject_id UUID,

    detail VARCHAR(128),

    occurred_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,

    read_at TIMESTAMPTZ
);


CREATE INDEX idx_notifications_recipient
    ON notifications(
        recipient_id,
        created_at DESC,
        id DESC
    );


CREATE INDEX idx_notifications_unread
    ON notifications(
        recipient_id,
        created_at DESC,
        id DESC
    )
    WHERE read_at IS NULL;


CREATE TABLE notification_inboxes (
    recipient_id UUID PRIMARY KEY,

    revision BIGINT NOT NULL,

    CONSTRAINT chk_notification_revision
        CHECK (revision >= 0)
);

ALTER TABLE notifications ADD COLUMN text TEXT;

ALTER TABLE notifications ALTER COLUMN text SET NOT NULL;

ALTER TABLE notifications
    ADD CONSTRAINT chk_notification_text
        CHECK (length(trim(text)) BETWEEN 1 AND 2000);

ALTER TABLE notifications
    DROP COLUMN type,
    DROP COLUMN project_id,
    DROP COLUMN subject_id,
    DROP COLUMN detail;
