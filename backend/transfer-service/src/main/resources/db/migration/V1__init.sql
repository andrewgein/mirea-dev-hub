CREATE TABLE project_transfers (
    id UUID PRIMARY KEY,

    project_id UUID NOT NULL,

    requester_id UUID NOT NULL,
    previous_owner_id UUID NOT NULL,

    motivation TEXT NOT NULL,

    status VARCHAR(255) NOT NULL,
    step VARCHAR(255),

    decided_by UUID,
    decision_comment TEXT,

    decided_at TIMESTAMPTZ,
    completed_at TIMESTAMPTZ,

    next_attempt_at TIMESTAMPTZ NOT NULL,

    attempts INTEGER NOT NULL DEFAULT 0,
    last_error TEXT,

    total_repositories BIGINT NOT NULL DEFAULT 0,
    completed_repositories BIGINT NOT NULL DEFAULT 0,

    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,

    version BIGINT NOT NULL DEFAULT 0,

    CONSTRAINT chk_transfer_status
        CHECK (status IN (
            'PENDING',
            'APPROVED',
            'REJECTED',
            'CANCELLED',
            'COMPLETED',
            'FAILED'
        )),

    CONSTRAINT chk_transfer_step
        CHECK (
            step IS NULL
            OR step IN (
                'LOCK_PROJECT',
                'PREPARE',
                'CHANGE_OWNER',
                'UPDATE_ACCESS',
                'TRANSFER_REPOSITORIES',
                'FINISH',
                'ABORT'
            )
        ),

    CONSTRAINT chk_transfer_approved_step
        CHECK (
            (status = 'APPROVED' AND step IS NOT NULL)
            OR
            (status <> 'APPROVED' AND step IS NULL)
        ),

    CONSTRAINT chk_transfer_different_owners
        CHECK (requester_id <> previous_owner_id),

    CONSTRAINT chk_transfer_progress
        CHECK (
            total_repositories >= 0
            AND completed_repositories >= 0
            AND completed_repositories <= total_repositories
        )
);


CREATE UNIQUE INDEX uq_active_project_transfer ON project_transfers(project_id) WHERE status IN ('PENDING', 'APPROVED');

CREATE INDEX idx_transfer_pending ON project_transfers(next_attempt_at, id) WHERE status = 'APPROVED';

CREATE INDEX idx_transfer_requester ON project_transfers(requester_id);

CREATE INDEX idx_transfer_previous_owner ON project_transfers(previous_owner_id);
