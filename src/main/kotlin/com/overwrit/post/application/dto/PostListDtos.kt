package com.overwrit.post.application.dto

import com.overwrit.post.domain.vo.AiUsage
import com.overwrit.post.domain.vo.PostKind
import com.overwrit.post.domain.vo.PostStatus
import java.time.Instant
import java.util.UUID

data class PageResponse<T>(
    val items: List<T>,
    /** 다음 쪽을 부를 때 cursor로 그대로 보낸다. 마지막 쪽이면 null */
    val nextCursor: String?,
)

data class MyPostItemDto(
    val id: UUID,
    val status: PostStatus,
    val kind: PostKind,
    /** 초안은 비어 있을 수 있다. */
    val title: String,
    val tags: List<String>,
    val createdAt: Instant,
    val editedAt: Instant,
    /** 한 번도 발행하지 않았으면 null. publishedAt이 editedAt보다 이르면 발행하지 않은 수정이 있다. */
    val publication: PostPublicationDto?,
)

data class PublicPostItemDto(
    val slug: String,
    val kind: PostKind,
    val title: String,
    val summary: String,
    val tags: List<String>,
    val aiUsage: AiUsage,
    val firstPublishedAt: Instant,
    val publishedAt: Instant,
)

data class TagResponse(
    val name: String,
    /** 공개 중인 글의 수 */
    val postCount: Long,
)
