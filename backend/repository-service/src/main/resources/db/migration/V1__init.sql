CREATE TABLE git_repositories (
    id UUID PRIMARY KEY,

    project_id UUID NOT NULL,

    name VARCHAR(64) NOT NULL,
    gitea_name VARCHAR(255) NOT NULL UNIQUE,

    gitea_id BIGINT UNIQUE,

    html_url TEXT,
    clone_url TEXT,
    ssh_url TEXT,

    status VARCHAR(255) NOT NULL,
    next_sync_at TIMESTAMPTZ NOT NULL,

    created_at TIMESTAMPTZ NOT NULL,

    CONSTRAINT uq_project_repository UNIQUE (project_id, name),

    CONSTRAINT chk_repository_status
        CHECK (status IN (
            'PENDING',
            'READY',
            'SYNC_ERROR'
        ))
);

CREATE INDEX idx_repositories_project ON git_repositories(project_id);
CREATE INDEX idx_repositories_sync ON git_repositories(next_sync_at, id);
