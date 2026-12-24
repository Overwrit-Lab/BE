package com.overwrit.post.infrastructure.persistence

import com.overwrit.global.MemberId
import com.overwrit.post.domain.entity.Post
import com.overwrit.post.domain.entity.PostDraft
import com.overwrit.post.domain.entity.PostVersionConflictException
import com.overwrit.post.domain.repository.PostRepository
import com.overwrit.post.domain.vo.PostContent
import com.overwrit.post.domain.vo.PostId
import com.overwrit.post.domain.vo.Tags
import com.overwrit.post.domain.vo.Title
import org.springframework.dao.OptimisticLockingFailureException
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Repository
import tools.jackson.databind.json.JsonMapper
import java.util.UUID

interface PostJpaRepository : JpaRepository<PostJpaEntity, UUID>

@Repository
class PostRepositoryImpl(
    private val rows: PostJpaRepository,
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
        }
    }

    private fun PostJpaEntity.update(post: Post) {
        status = post.status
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
            draft =
                PostDraft(
                    kind = kind,
                    title = Title(title),
                    content = PostContent.restore(contentSchemaVersion, json.readValue(content, List::class.java)),
                    tags = Tags(tags),
                    aiUsage = aiUsage,
                ),
            version = checkNotNull(version),
            createdAt = createdAt,
            updatedAt = updatedAt,
            editedAt = editedAt,
        )
}
