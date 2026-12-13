CREATE TABLE gitea_accounts (
    user_id UUID PRIMARY KEY,
    gitea_user_id BIGINT NOT NULL UNIQUE,
    gitea_username VARCHAR(255) NOT NULL,
    linked_at TIMESTAMPTZ NOT NULL
);
