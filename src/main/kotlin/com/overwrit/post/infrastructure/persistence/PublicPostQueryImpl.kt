package com.overwrit.post.infrastructure.persistence

import com.overwrit.post.application.dto.PostContentDto
import com.overwrit.post.application.dto.PublicPostResponse
import com.overwrit.post.application.port.PublicPostQuery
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
}
