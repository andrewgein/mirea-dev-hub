CREATE TABLE profiles (
    id UUID PRIMARY KEY,

    username VARCHAR(32) NOT NULL UNIQUE,

    first_name VARCHAR(100),
    last_name VARCHAR(100),
    middle_name VARCHAR(100),

    bio VARCHAR(1000),

    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);
