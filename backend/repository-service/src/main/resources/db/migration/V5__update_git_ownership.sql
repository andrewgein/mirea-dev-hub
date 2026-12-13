DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM git_repositories)
        OR EXISTS (SELECT 1 FROM gitea_accounts)
    THEN
        RAISE EXCEPTION
            'Existing Git repositories or accounts require migration';
    END IF;
END $$;


ALTER TABLE gitea_accounts
    ALTER COLUMN gitea_user_id DROP NOT NULL;

ALTER TABLE gitea_accounts
    RENAME COLUMN linked_at TO created_at;

ALTER TABLE gitea_accounts
    ADD COLUMN next_sync_at TIMESTAMPTZ
        NOT NULL DEFAULT NOW();

ALTER TABLE gitea_accounts
    ADD CONSTRAINT uq_gitea_account_username
        UNIQUE (gitea_username);

CREATE INDEX idx_gitea_accounts_pending
    ON gitea_accounts(next_sync_at, user_id)
    WHERE gitea_user_id IS NULL;


ALTER TABLE git_repositories
    DROP CONSTRAINT uq_project_repository;

ALTER TABLE git_repositories
    DROP COLUMN gitea_name,
    DROP COLUMN html_url,
    DROP COLUMN ssh_url;

ALTER TABLE git_repositories
    ADD COLUMN owner_id UUID NOT NULL,
    ADD COLUMN owner_username VARCHAR(255) NOT NULL;

ALTER TABLE git_repositories
    ADD CONSTRAINT uq_repository_owner_name
        UNIQUE (owner_id, name);

ALTER TABLE git_repositories
    ADD CONSTRAINT fk_repository_owner
        FOREIGN KEY (owner_id)
        REFERENCES gitea_accounts(user_id);
