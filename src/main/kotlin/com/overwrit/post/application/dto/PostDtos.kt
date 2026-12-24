package com.overwrit.post.application.dto

import com.fasterxml.jackson.annotation.JsonProperty
import com.overwrit.post.domain.entity.Post
import com.overwrit.post.domain.entity.PostDraft
import com.overwrit.post.domain.entity.PostPublication
import com.overwrit.post.domain.vo.AiUsage
import com.overwrit.post.domain.vo.PostContent
import com.overwrit.post.domain.vo.PostKind
import com.overwrit.post.domain.vo.PostOrigin
import com.overwrit.post.domain.vo.PostStatus
import com.overwrit.post.domain.vo.Tags
import com.overwrit.post.domain.vo.Title
import java.time.Instant
import java.util.UUID

data class CreatePostRequest(
    val kind: PostKind,
    val origin: PostOrigin = PostOrigin.WRITTEN,
)

data class SavePostRequest(
    /** 글을 열거나 저장했을 때 받은 버전 */
    val version: Long,
    val kind: PostKind,
    val title: String,
    val content: PostContentDto,
    val tags: List<String>,
    /** 아직 고르지 않았으면 null을 보낸다. 빠뜨리면 거부한다. */
    @param:JsonProperty(required = true)
    val aiUsage: AiUsage?,
)

/** 블록 형식은 FE의 docs/BLOCKS.md에 있다. */
data class PostContentDto(
    val schemaVersion: Int,
    val blocks: List<Any?>,
)

data class PostResponse(
    val id: UUID,
    val status: PostStatus,
    val origin: PostOrigin,
    val version: Long,
    val kind: PostKind,
    val title: String,
    val content: PostContentDto,
    val tags: List<String>,
    val aiUsage: AiUsage?,
    val createdAt: Instant,
    val editedAt: Instant,
    /** 한 번도 발행하지 않았으면 null. publishedAt이 editedAt보다 이르면 발행하지 않은 수정이 있다. */
    val publication: PostPublicationDto?,
)

data class PostPublicationDto(
    val slug: String,
    val summary: String,
    val firstPublishedAt: Instant,
    val publishedAt: Instant,
)

/** 자동 저장이 잦으므로 본문을 돌려보내지 않는다. */
data class SavePostResponse(
    /** 다음에 저장할 때 보낼 버전 */
    val version: Long,
    val editedAt: Instant,
)

data class PublishPostRequest(
    /** 글을 열거나 저장했을 때 받은 버전 */
    val version: Long,
    /** 첫 발행에는 꼭 있어야 한다. 그 뒤로는 바꿀 수 없으므로 보내지 않아도 된다. */
    val slug: String?,
    val summary: String,
)

data class PublishPostResponse(
    /** 다음에 저장할 때 보낼 버전 */
    val version: Long,
    val slug: String,
    val firstPublishedAt: Instant,
    val publishedAt: Instant,
)

data class UnpublishPostResponse(
    /** 다음에 저장할 때 보낼 버전 */
    val version: Long,
)

/** 독자에게 보이는 글 */
data class PublicPostResponse(
    val slug: String,
    val kind: PostKind,
    val title: String,
    val summary: String,
    val content: PostContentDto,
    val tags: List<String>,
    val aiUsage: AiUsage,
    val firstPublishedAt: Instant,
    val publishedAt: Instant,
)

fun SavePostRequest.toDraft() =
    PostDraft(kind, Title(title), PostContent.of(content.schemaVersion, content.blocks), Tags.of(tags), aiUsage)

fun Post.toResponse(publication: PostPublication? = null) =
    PostResponse(
        id = id.value,
        status = status,
        origin = origin,
        version = version,
        kind = draft.kind,
        title = draft.title.value,
        content = PostContentDto(draft.content.schemaVersion, draft.content.blocks),
        tags = draft.tags.values,
        aiUsage = draft.aiUsage,
        createdAt = createdAt,
        editedAt = editedAt,
        publication =
            publication?.let {
                PostPublicationDto(
                    slug = checkNotNull(slug).value,
                    summary = it.summary.value,
                    firstPublishedAt = checkNotNull(firstPublishedAt),
                    publishedAt = it.publishedAt,
                )
            },
    )
