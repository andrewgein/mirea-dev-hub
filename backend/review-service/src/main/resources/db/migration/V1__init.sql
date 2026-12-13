CREATE TABLE review_requirements (
    id UUID PRIMARY KEY,

    project_id UUID NOT NULL,
    repository_id UUID NOT NULL,
    author_id UUID NOT NULL,

    title VARCHAR(255) NOT NULL,
    description TEXT NOT NULL,

    mandatory BOOLEAN NOT NULL DEFAULT TRUE,

    status VARCHAR(255) NOT NULL,

    issue_number BIGINT,
    pull_request_number BIGINT,

    submitted_by UUID,
    decision_by UUID,
    decision_comment TEXT,

    next_sync_at TIMESTAMPTZ NOT NULL,

    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,

    version BIGINT NOT NULL DEFAULT 0,

    CONSTRAINT chk_requirement_status
        CHECK (status IN (
            'OPEN',
            'SUBMITTED',
            'ACCEPTED',
            'WAIVED'
        )),

    CONSTRAINT uq_requirement_issue
        UNIQUE (repository_id, issue_number),

    CONSTRAINT chk_issue_number
        CHECK (
            issue_number IS NULL
            OR issue_number > 0
        ),

    CONSTRAINT chk_pull_request_number
        CHECK (
            pull_request_number IS NULL
            OR pull_request_number > 0
        ),

    CONSTRAINT chk_requirement_submission
        CHECK (
            status NOT IN ('SUBMITTED', 'ACCEPTED')
            OR (
                issue_number IS NOT NULL
                AND pull_request_number IS NOT NULL
                AND submitted_by IS NOT NULL
            )
        )
);

CREATE INDEX idx_requirements_project
    ON review_requirements(project_id, created_at DESC);

CREATE INDEX idx_requirements_pending_issue
    ON review_requirements(next_sync_at, id)
    WHERE issue_number IS NULL AND status = 'OPEN';

CREATE INDEX idx_requirements_blocking
    ON review_requirements(project_id)
    WHERE mandatory = TRUE
        AND status IN ('OPEN', 'SUBMITTED');


CREATE TABLE review_assessments (
    id UUID PRIMARY KEY,

    project_id UUID NOT NULL,
    expert_id UUID NOT NULL,

    recommendation VARCHAR(255) NOT NULL,

    comment TEXT NOT NULL,

    created_at TIMESTAMPTZ NOT NULL,

    CONSTRAINT chk_review_recommendation
        CHECK (recommendation IN (
            'CHANGES_REQUIRED',
            'RECOMMEND_PILOT',
            'REJECT'
        ))
);

CREATE INDEX idx_assessments_project
    ON review_assessments(project_id, created_at DESC);


CREATE TABLE requirement_actions (
    id UUID PRIMARY KEY,

    requirement_id UUID NOT NULL,
    actor_id UUID NOT NULL,

    action VARCHAR(255) NOT NULL,

    comment TEXT,

    pull_request_number BIGINT,

    created_at TIMESTAMPTZ NOT NULL,

    CONSTRAINT fk_action_requirement
        FOREIGN KEY (requirement_id)
        REFERENCES review_requirements(id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_requirement_action
        CHECK (action IN (
            'CREATED',
            'SUBMITTED',
            'ACCEPT',
            'RETURN',
            'WAIVE'
        ))
);

CREATE INDEX idx_requirement_actions
    ON requirement_actions(
        requirement_id,
        created_at DESC
    );
