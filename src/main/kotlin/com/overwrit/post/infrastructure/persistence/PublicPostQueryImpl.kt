package com.overwrit.post.infrastructure.persistence

import com.overwrit.post.application.dto.PageCursor
import com.overwrit.post.application.dto.PostContentDto
import com.overwrit.post.application.dto.PublicPostItemDto
import com.overwrit.post.application.dto.PublicPostResponse
import com.overwrit.post.application.dto.TagResponse
import com.overwrit.post.application.port.PublicPostQuery
import org.springframework.data.domain.Limit
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import tools.jackson.databind.json.JsonMapper
import java.time.Instant
import java.util.UUID

interface PostPublicationJpaRepository : JpaRepository<PostPublicationJpaEntity, UUID> {
    @Query(
        """
        select post.firstPublishedAt as firstPublishedAt, publication as publication
        from PostJpaEntity post join PostPublicationJpaEntity publication on publication.postId = post.id
        where post.authorId = :authorId and post.slug = :slug
          and post.status = com.overwrit.post.domain.vo.PostStatus.PUBLISHED
        """,
    )
    fun findPublished(
        authorId: UUID,
        slug: String,
    ): PublishedPostRow?

    @Query(
        """
        select new com.overwrit.post.application.dto.PublicPostItemDto(
          post.slug, publication.kind, publication.title, publication.summary, publication.tags,
          publication.aiUsage, post.firstPublishedAt, publication.publishedAt)
        from PostJpaEntity post join PostPublicationJpaEntity publication on publication.postId = post.id
        where post.authorId = :authorId and post.status = com.overwrit.post.domain.vo.PostStatus.PUBLISHED
          and (post.firstPublishedAt, post.slug) < (:firstPublishedAt, :slug)
          and (:tag is null or array_position(publication.tags, cast(:tag as string)) > 0)
        order by post.firstPublishedAt desc, post.slug desc
        """,
    )
    fun findPublishedList(
        authorId: UUID,
        tag: String?,
        firstPublishedAt: Instant,
        slug: String,
        limit: Limit,
    ): List<PublicPostItemDto>

    @Query(
        """
        SELECT tag AS "name", count(*) AS "postCount"
        FROM posts post JOIN post_publications publication ON publication.post_id = post.id
          CROSS JOIN unnest(publication.tags) AS tag
        WHERE post.author_id = :authorId AND post.status = 'PUBLISHED'
        GROUP BY tag
        ORDER BY count(*) DESC, tag
        """,
        nativeQuery = true,
    )
    fun countTags(authorId: UUID): List<TagCountRow>
}

interface TagCountRow {
    val name: String
    val postCount: Long
}

interface PublishedPostRow {
    val firstPublishedAt: Instant
    val publication: PostPublicationJpaEntity
}

@Repository
class PublicPostQueryImpl(
    private val rows: PostPublicationJpaRepository,
    private val json: JsonMapper,
) : PublicPostQuery {
    override fun find(
        memberId: UUID,
        slug: String,
    ): PublicPostResponse? =
        rows.findPublished(memberId, slug)?.let { row ->
            val publication = row.publication
            PublicPostResponse(
                slug = slug,
                kind = publication.kind,
                title = publication.title,
                summary = publication.summary,
                content =
                    PostContentDto(
                        publication.contentSchemaVersion,
                        json.readValue(publication.content, List::class.java),
                    ),
                tags = publication.tags,
                aiUsage = publication.aiUsage,
                firstPublishedAt = row.firstPublishedAt,
                publishedAt = publication.publishedAt,
            )
        }

    override fun list(
        memberId: UUID,
        tag: String?,
        after: PageCursor<String>,
        limit: Int,
    ): List<PublicPostItemDto> = rows.findPublishedList(memberId, tag, after.at, after.key, Limit.of(limit))

    override fun countTags(memberId: UUID): List<TagResponse> =
        rows.countTags(memberId).map { TagResponse(it.name, it.postCount) }
}
