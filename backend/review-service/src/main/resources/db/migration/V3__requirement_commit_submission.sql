ALTER TABLE review_requirements
    ADD COLUMN submitted_commit_sha VARCHAR(64),
    ADD COLUMN submitted_branch VARCHAR(255),
    ADD COLUMN submission_comment TEXT;

ALTER TABLE requirement_actions
    ADD COLUMN submitted_commit_sha VARCHAR(64),
    ADD COLUMN submitted_branch VARCHAR(255);

ALTER TABLE review_requirements DROP CONSTRAINT chk_requirement_submission;
ALTER TABLE review_requirements ADD CONSTRAINT chk_requirement_submission CHECK (
    status NOT IN ('SUBMITTED', 'ACCEPTED') OR (
        issue_number IS NOT NULL AND submitted_by IS NOT NULL AND (
            pull_request_number IS NOT NULL OR (
                submitted_commit_sha IS NOT NULL AND submitted_branch IS NOT NULL
            )
        )
    )
);
