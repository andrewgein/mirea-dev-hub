CREATE TABLE project_members (
    id UUID PRIMARY KEY,

    project_id UUID NOT NULL,
    user_id UUID NOT NULL,

    role VARCHAR(255) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,

    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,

    version BIGINT NOT NULL DEFAULT 0,

    CONSTRAINT uq_project_member
        UNIQUE (project_id, user_id),

    CONSTRAINT chk_project_member_role
        CHECK (role IN (
            'VIEWER',
            'DEVELOPER',
            'MAINTAINER'
        ))
);

CREATE INDEX idx_project_members_active_project ON project_members(project_id) WHERE active = TRUE;
CREATE INDEX idx_project_members_active_user ON project_members(user_id) WHERE active = TRUE;
