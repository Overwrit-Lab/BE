package com.overwrit.post.application.dto

import com.fasterxml.jackson.annotation.JsonProperty
import com.overwrit.post.domain.entity.Post
import com.overwrit.post.domain.entity.PostDraft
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
)

/** 자동 저장이 잦으므로 본문을 돌려보내지 않는다. */
data class SavePostResponse(
    /** 다음에 저장할 때 보낼 버전 */
    val version: Long,
    val editedAt: Instant,
)

fun SavePostRequest.toDraft() =
    PostDraft(kind, Title(title), PostContent.of(content.schemaVersion, content.blocks), Tags(tags), aiUsage)

fun Post.toResponse() =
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
    )
