CREATE TABLE projects (
    id UUID PRIMARY KEY,

    owner_id UUID NOT NULL,

    name VARCHAR(255) NOT NULL,
    description TEXT NOT NULL,

    type VARCHAR(255) NOT NULL,
    status VARCHAR(255) NOT NULL,
    visibility VARCHAR(255) NOT NULL,

    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,

    version BIGINT NOT NULL DEFAULT 0,

    CONSTRAINT chk_project_type
        CHECK (type IN (
            'COURSEWORK',
            'GRADUATION_WORK',
            'HACKATHON',
            'RESEARCH',
            'PERSONAL',
            'OTHER'
        )),

    CONSTRAINT chk_project_status
        CHECK (status IN (
            'IN_DEVELOPMENT',
            'SUSPENDED',
            'COMPLETED',
            'ARCHIVED'
        )),

    CONSTRAINT chk_project_visibility
        CHECK (visibility IN (
            'PRIVATE',
            'UNIVERSITY'
        ))
);

CREATE INDEX idx_projects_owner ON projects(owner_id);

CREATE INDEX idx_projects_type ON projects(type);

CREATE INDEX idx_projects_status ON projects(status);

CREATE INDEX idx_projects_visibility ON projects(visibility);

CREATE INDEX idx_projects_created_at ON projects(created_at DESC, id DESC);
