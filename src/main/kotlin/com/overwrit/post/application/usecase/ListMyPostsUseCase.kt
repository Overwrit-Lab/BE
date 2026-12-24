package com.overwrit.post.application.usecase

import com.overwrit.post.application.dto.MyPostItemDto
import com.overwrit.post.application.dto.PageCursor
import com.overwrit.post.application.dto.PageResponse
import com.overwrit.post.application.dto.pageOf
import com.overwrit.post.application.port.MyPostQuery
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

/** 필자가 자기 글을 초안과 비공개 글까지 본다. */
@Service
class ListMyPostsUseCase(
    private val myPosts: MyPostQuery,
) {
    @Transactional(readOnly = true)
    fun execute(
        memberId: UUID,
        cursor: String?,
    ): PageResponse<MyPostItemDto> {
        val after = PageCursor.of(cursor, anyKey = UUID(0, 0), toKey = ::uuidOrNull)
        return pageOf(myPosts.list(memberId, after, PageCursor.PAGE_SIZE + 1)) { PageCursor(it.editedAt, it.id) }
    }

    private fun uuidOrNull(text: String): UUID? =
        try {
            UUID.fromString(text)
        } catch (_: IllegalArgumentException) {
            null
        }
}
