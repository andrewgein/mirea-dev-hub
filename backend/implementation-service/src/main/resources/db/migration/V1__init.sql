CREATE TABLE project_implementations (
    project_id UUID PRIMARY KEY,
    status VARCHAR(255) NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_implementation_status
        CHECK (status IN (
            'UNDER_REVIEW',
            'CHANGES_REQUIRED',
            'READY_FOR_PILOT',
            'PILOT_IMPLEMENTATION',
            'IMPLEMENTED',
            'REJECTED'
        ))
);

CREATE INDEX idx_implementation_status ON project_implementations(status);

CREATE TABLE implementation_transitions (
    id UUID PRIMARY KEY,

    project_id UUID NOT NULL,

    previous_status VARCHAR(255) NOT NULL,
    new_status VARCHAR(255) NOT NULL,

    changed_by UUID NOT NULL,

    comment TEXT,

    implementation_version BIGINT NOT NULL,

    created_at TIMESTAMPTZ NOT NULL,

    CONSTRAINT fk_transition_implementation
        FOREIGN KEY (project_id)
        REFERENCES project_implementations(project_id)
        ON DELETE RESTRICT,

    CONSTRAINT uq_transition_version
        UNIQUE (project_id, implementation_version),

    CONSTRAINT chk_transition_status_changed
        CHECK (previous_status <> new_status),

    CONSTRAINT chk_transition_comment
        CHECK (
            new_status NOT IN (
                'CHANGES_REQUIRED',
                'REJECTED'
            )
            OR (
                comment IS NOT NULL
                AND length(trim(comment)) > 0
            )
        )
);
