CREATE INDEX ix_posts_author_id_edited_at_id ON posts (author_id, edited_at DESC, id DESC);
CREATE INDEX ix_posts_author_id_first_published_at_slug ON posts (author_id, first_published_at DESC, slug DESC)
    WHERE status = 'PUBLISHED';
