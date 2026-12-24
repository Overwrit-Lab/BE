package com.overwrit.post.infrastructure.persistence

import com.overwrit.post.application.dto.MyPostItemDto
import com.overwrit.post.application.dto.PageCursor
import com.overwrit.post.application.dto.PostPublicationDto
import com.overwrit.post.application.port.MyPostQuery
import com.overwrit.post.domain.vo.PostKind
import com.overwrit.post.domain.vo.PostStatus
import org.springframework.data.domain.Limit
import org.springframework.stereotype.Repository
import java.time.Instant
import java.util.UUID

/** 본문은 글마다 1MB까지 커질 수 있어 읽지 않는다. */
interface MyPostRow {
    val id: UUID
    val status: PostStatus
    val kind: PostKind
    val title: String
    val tags: List<String>
    val createdAt: Instant
    val editedAt: Instant
    val slug: String?
    val firstPublishedAt: Instant?
    val summary: String?
    val publishedAt: Instant?
}

@Repository
class MyPostQueryImpl(
    private val rows: PostJpaRepository,
) : MyPostQuery {
    override fun list(
        memberId: UUID,
        after: PageCursor<UUID>,
        limit: Int,
    ): List<MyPostItemDto> = rows.findMine(memberId, after.at, after.key, Limit.of(limit)).map { it.toDto() }

    private fun MyPostRow.toDto() =
        MyPostItemDto(
            id = id,
            status = status,
            kind = kind,
            title = title,
            tags = tags,
            createdAt = createdAt,
            editedAt = editedAt,
            publication =
                slug?.let {
                    PostPublicationDto(
                        slug = it,
                        summary = checkNotNull(summary),
                        firstPublishedAt = checkNotNull(firstPublishedAt),
                        publishedAt = checkNotNull(publishedAt),
                    )
                },
        )
}
