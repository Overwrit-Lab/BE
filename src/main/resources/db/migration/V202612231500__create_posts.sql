CREATE TABLE posts (
    id                     uuid        NOT NULL,
    author_id              uuid        NOT NULL,
    kind                   text        NOT NULL,
    origin                 text        NOT NULL,
    status                 text        NOT NULL,
    slug                   text,
    title                  text        NOT NULL,
    content                jsonb       NOT NULL,
    content_schema_version integer     NOT NULL,
    tags                   text[]      NOT NULL,
    ai_usage               text,
    version                bigint      NOT NULL,
    created_at             timestamptz NOT NULL,
    updated_at             timestamptz NOT NULL,
    edited_at              timestamptz NOT NULL,
    first_published_at     timestamptz,
    deleted_at             timestamptz,
    CONSTRAINT pk_posts PRIMARY KEY (id),
    CONSTRAINT uq_posts_author_id_slug UNIQUE (author_id, slug),
    CONSTRAINT ck_posts_kind CHECK (kind IN ('DEV', 'PAPER')),
    CONSTRAINT ck_posts_origin CHECK (origin IN ('WRITTEN', 'IMPORTED')),
    CONSTRAINT ck_posts_status CHECK (status IN ('DRAFT', 'PUBLISHED', 'PRIVATE')),
    CONSTRAINT ck_posts_ai_usage CHECK (ai_usage IN ('NONE', 'ASSISTED', 'DRAFTED', 'GENERATED')),
    CONSTRAINT ck_posts_title CHECK (char_length(title) <= 200),
    CONSTRAINT ck_posts_slug CHECK (char_length(slug) BETWEEN 1 AND 200),
    CONSTRAINT ck_posts_content CHECK (jsonb_typeof(content) = 'array'),
    CONSTRAINT ck_posts_published CHECK (
        (status = 'DRAFT') = (slug IS NULL)
        AND (status = 'DRAFT') = (first_published_at IS NULL)
    ),
    CONSTRAINT ck_posts_deleted CHECK (deleted_at IS NULL OR status <> 'PUBLISHED')
);
