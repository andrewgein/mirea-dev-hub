ALTER TABLE requirement_actions DROP CONSTRAINT chk_requirement_action;
ALTER TABLE requirement_actions ADD CONSTRAINT chk_requirement_action
    CHECK (action IN ('CREATED', 'SUBMITTED', 'ACCEPT', 'RETURN', 'WAIVE', 'WITHDRAWN'));
