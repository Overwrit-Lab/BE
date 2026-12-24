CREATE TABLE members (
    id         uuid        NOT NULL,
    name       text        NOT NULL,
    created_at timestamptz NOT NULL,
    updated_at timestamptz NOT NULL,
    CONSTRAINT pk_members PRIMARY KEY (id),
    CONSTRAINT ck_members_name CHECK (char_length(name) BETWEEN 1 AND 30)
);

CREATE TABLE member_identities (
    id               uuid        NOT NULL,
    member_id        uuid        NOT NULL,
    provider         text        NOT NULL,
    provider_user_id text        NOT NULL,
    created_at       timestamptz NOT NULL,
    CONSTRAINT pk_member_identities PRIMARY KEY (id),
    CONSTRAINT fk_member_identities_members FOREIGN KEY (member_id) REFERENCES members (id) ON DELETE CASCADE,
    CONSTRAINT uq_member_identities_provider_provider_user_id UNIQUE (provider, provider_user_id),
    CONSTRAINT uq_member_identities_member_id_provider UNIQUE (member_id, provider),
    CONSTRAINT ck_member_identities_provider CHECK (provider IN ('GITHUB', 'GOOGLE'))
);
