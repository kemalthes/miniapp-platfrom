--liquibase formatted sql

--changeset kemalthes:1-admin-auth-schema
CREATE TABLE realms (
    id UUID PRIMARY KEY,
    code VARCHAR(100) NOT NULL UNIQUE,
    name VARCHAR(255) NOT NULL,
    description VARCHAR(1000000),
    status VARCHAR(255) NOT NULL,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL
);

CREATE TABLE platform_users (
    id UUID PRIMARY KEY,
    username VARCHAR(255) NOT NULL UNIQUE,
    email VARCHAR(255) UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    global_role VARCHAR(100) NOT NULL,
    realm_id UUID,
    status VARCHAR(255) NOT NULL,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    CONSTRAINT fk_platform_users_realm
        FOREIGN KEY (realm_id) REFERENCES realms (id)
        ON DELETE SET NULL,
    CONSTRAINT ch_platform_users_global_role_check
        CHECK (global_role IN ('ROOT', 'PLATFORM_ADMIN', 'PLATFORM_AUDITOR')),
    CONSTRAINT ch_platform_users_role_realm_scope
        CHECK (
            (global_role = 'ROOT' AND realm_id IS NULL)
            OR (global_role <> 'ROOT' AND realm_id IS NOT NULL)
        )
);

CREATE TABLE admin_refresh_tokens (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL,
    token_hash VARCHAR(128) NOT NULL UNIQUE,
    status VARCHAR(50) NOT NULL,
    expires_at TIMESTAMP NOT NULL,
    revoked_at TIMESTAMP,
    replaced_by_token_hash VARCHAR(128),
    created_at TIMESTAMP NOT NULL,
    CONSTRAINT fk_admin_refresh_tokens_user
        FOREIGN KEY (user_id) REFERENCES platform_users (id)
        ON DELETE CASCADE
);

CREATE INDEX idx_realms_code ON realms (code);
CREATE INDEX idx_platform_users_username ON platform_users (username);
CREATE INDEX idx_platform_users_global_role ON platform_users (global_role);
CREATE INDEX idx_platform_users_realm_id ON platform_users (realm_id);
CREATE INDEX idx_admin_refresh_tokens_user_id ON admin_refresh_tokens (user_id);
CREATE INDEX idx_admin_refresh_tokens_token_hash ON admin_refresh_tokens (token_hash);
CREATE INDEX idx_admin_refresh_tokens_status ON admin_refresh_tokens (status);
