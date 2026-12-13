CREATE TABLE project_locks (
    operation_id UUID PRIMARY KEY,
    project_id UUID NOT NULL REFERENCES projects(id),
    released BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE UNIQUE INDEX uq_active_project_lock ON project_locks(project_id) WHERE released = FALSE;
