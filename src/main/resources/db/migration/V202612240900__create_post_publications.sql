CREATE TABLE post_publications (
    post_id                uuid        NOT NULL,
    kind                   text        NOT NULL,
    title                  text        NOT NULL,
    summary                text        NOT NULL,
    content                jsonb       NOT NULL,
    content_schema_version integer     NOT NULL,
    tags                   text[]      NOT NULL,
    ai_usage               text        NOT NULL,
    published_at           timestamptz NOT NULL,
    CONSTRAINT pk_post_publications PRIMARY KEY (post_id),
    CONSTRAINT fk_post_publications_posts FOREIGN KEY (post_id) REFERENCES posts (id) ON DELETE CASCADE,
    CONSTRAINT ck_post_publications_kind CHECK (kind IN ('DEV', 'PAPER')),
    CONSTRAINT ck_post_publications_ai_usage CHECK (ai_usage IN ('NONE', 'ASSISTED', 'DRAFTED', 'GENERATED')),
    CONSTRAINT ck_post_publications_title CHECK (char_length(title) BETWEEN 1 AND 200),
    CONSTRAINT ck_post_publications_summary CHECK (char_length(summary) <= 300),
    CONSTRAINT ck_post_publications_content CHECK (jsonb_typeof(content) = 'array')
);
