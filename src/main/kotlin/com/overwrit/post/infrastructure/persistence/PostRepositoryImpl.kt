package com.overwrit.post.infrastructure.persistence

import com.overwrit.global.MemberId
import com.overwrit.post.domain.entity.Post
import com.overwrit.post.domain.entity.PostDraft
import com.overwrit.post.domain.entity.PostPublication
import com.overwrit.post.domain.entity.PostSlugTakenException
import com.overwrit.post.domain.entity.PostVersionConflictException
import com.overwrit.post.domain.repository.PostRepository
import com.overwrit.post.domain.vo.PostContent
import com.overwrit.post.domain.vo.PostId
import com.overwrit.post.domain.vo.Slug
import com.overwrit.post.domain.vo.Summary
import com.overwrit.post.domain.vo.Tags
import com.overwrit.post.domain.vo.Title
import org.hibernate.exception.ConstraintViolationException
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.dao.OptimisticLockingFailureException
import org.springframework.data.domain.Limit
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Repository
import tools.jackson.databind.json.JsonMapper
import java.time.Instant
import java.util.UUID

interface PostJpaRepository : JpaRepository<PostJpaEntity, UUID> {
    @Query(
        """
        select post.id as id, post.status as status, post.kind as kind, post.title as title, post.tags as tags,
          post.createdAt as createdAt, post.editedAt as editedAt,
          post.slug as slug, post.firstPublishedAt as firstPublishedAt,
          publication.summary as summary, publication.publishedAt as publishedAt
        from PostJpaEntity post left join PostPublicationJpaEntity publication on publication.postId = post.id
        where post.authorId = :authorId and (post.editedAt, post.id) < (:editedAt, :id)
        order by post.editedAt desc, post.id desc
        """,
    )
    fun findMine(
        authorId: UUID,
        editedAt: Instant,
        id: UUID,
        limit: Limit,
    ): List<MyPostRow>
}

@Repository
class PostRepositoryImpl(
    private val rows: PostJpaRepository,
    private val publications: PostPublicationJpaRepository,
    private val json: JsonMapper,
) : PostRepository {
    override fun find(id: PostId): Post? = rows.findByIdOrNull(id.value)?.toDomain()

    override fun save(post: Post): Post {
        // 같은 트랜잭션에서 읽은 글이면 그 행이 그대로 나오고, 버전은 Hibernate가 비교한다.
        val row = rows.findByIdOrNull(post.id.value)?.apply { update(post) } ?: post.toRow()
        return try {
            rows.saveAndFlush(row).toDomain()
        } catch (_: OptimisticLockingFailureException) {
            throw PostVersionConflictException()
        } catch (exception: DataIntegrityViolationException) {
            val constraint = (exception.cause as? ConstraintViolationException)?.constraintName
            throw if (constraint == "uq_posts_author_id_slug") PostSlugTakenException() else exception
        }
    }

    override fun publish(
        post: Post,
        publication: PostPublication,
    ): Post {
        val saved = save(post)
        publications.save(publication.toRow(post.id))
        return saved
    }

    override fun findPublication(id: PostId): PostPublication? = publications.findByIdOrNull(id.value)?.toDomain()

    private fun PostJpaEntity.update(post: Post) {
        status = post.status
        slug = post.slug?.value
        firstPublishedAt = post.firstPublishedAt
        kind = post.draft.kind
        title = post.draft.title.value
        content = json.writeValueAsString(post.draft.content.blocks)
        contentSchemaVersion = post.draft.content.schemaVersion
        tags = post.draft.tags.values
        aiUsage = post.draft.aiUsage
        updatedAt = post.updatedAt
        editedAt = post.editedAt
    }

    private fun Post.toRow() =
        PostJpaEntity(
            id = id.value,
            authorId = authorId.value,
            origin = origin,
            createdAt = createdAt,
            status = status,
            slug = slug?.value,
            firstPublishedAt = firstPublishedAt,
            kind = draft.kind,
            title = draft.title.value,
            content = json.writeValueAsString(draft.content.blocks),
            contentSchemaVersion = draft.content.schemaVersion,
            tags = draft.tags.values,
            aiUsage = draft.aiUsage,
            updatedAt = updatedAt,
            editedAt = editedAt,
        )

    private fun PostJpaEntity.toDomain() =
        Post(
            id = PostId(id),
            authorId = MemberId(authorId),
            origin = origin,
            status = status,
            slug = slug?.let(Slug::of),
            firstPublishedAt = firstPublishedAt,
            draft =
                PostDraft(
                    kind = kind,
                    title = Title(title),
                    content = restoreContent(contentSchemaVersion, content),
                    tags = Tags(tags),
                    aiUsage = aiUsage,
                ),
            version = checkNotNull(version),
            createdAt = createdAt,
            updatedAt = updatedAt,
            editedAt = editedAt,
        )

    private fun PostPublication.toRow(postId: PostId) =
        PostPublicationJpaEntity(
            postId = postId.value,
            kind = kind,
            title = title.value,
            summary = summary.value,
            content = json.writeValueAsString(content.blocks),
            contentSchemaVersion = content.schemaVersion,
            tags = tags.values,
            aiUsage = aiUsage,
            publishedAt = publishedAt,
        )

    private fun PostPublicationJpaEntity.toDomain() =
        PostPublication(
            kind = kind,
            title = Title(title),
            summary = Summary(summary),
            content = restoreContent(contentSchemaVersion, content),
            tags = Tags(tags),
            aiUsage = aiUsage,
            publishedAt = publishedAt,
        )

    private fun restoreContent(
        schemaVersion: Int,
        blocks: String,
    ) = PostContent.restore(schemaVersion, json.readValue(blocks, List::class.java))
}
