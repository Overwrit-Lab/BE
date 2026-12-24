package com.overwrit.post.application.usecase

import com.overwrit.post.application.dto.PageCursor
import com.overwrit.post.application.dto.PageResponse
import com.overwrit.post.application.dto.PublicPostItemDto
import com.overwrit.post.application.dto.pageOf
import com.overwrit.post.application.port.PublicPostQuery
import com.overwrit.post.domain.vo.Slug
import com.overwrit.post.domain.vo.Tags
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

/** 독자가 블로그의 공개 글을 훑어본다. */
@Service
class ListPublicPostsUseCase(
    private val publicPosts: PublicPostQuery,
) {
    /** [tag] 가 없으면 모든 글을 찾는다. */
    @Transactional(readOnly = true)
    fun execute(
        memberId: UUID,
        tag: String?,
        cursor: String?,
    ): PageResponse<PublicPostItemDto> {
        val name = tag?.let { Tags.of(listOf(it)).values.single() }
        // 글 ID에는 초안을 만든 시각이 들어 있어 독자에게 보내지 않는다. 필자마다 겹치지 않는 주소를 대신 쓴다.
        val after = PageCursor.of(cursor, anyKey = "", toKey = { Slug.orNull(it)?.value })
        return pageOf(publicPosts.list(memberId, name, after, PageCursor.PAGE_SIZE + 1)) {
            PageCursor(it.firstPublishedAt, it.slug)
        }
    }
}
