ALTER TABLE projects DROP CONSTRAINT chk_project_visibility;

ALTER TABLE projects ADD CONSTRAINT chk_project_visibility
    CHECK (visibility IN ('PRIVATE', 'RESTRICTED', 'UNIVERSITY'));
