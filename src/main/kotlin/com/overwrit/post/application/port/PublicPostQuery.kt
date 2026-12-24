package com.overwrit.post.application.port

import com.overwrit.post.application.dto.PageCursor
import com.overwrit.post.application.dto.PublicPostItemDto
import com.overwrit.post.application.dto.PublicPostResponse
import com.overwrit.post.application.dto.TagResponse
import java.util.UUID

/** 모두 공개 중인 글만 찾는다. */
interface PublicPostQuery {
    fun find(
        memberId: UUID,
        slug: String,
    ): PublicPostResponse?

    /** 첫 발행 최신순으로, [after] 다음 글부터 찾는다. [tag] 가 있으면 그 태그가 붙은 글만 찾는다. */
    fun list(
        memberId: UUID,
        tag: String?,
        after: PageCursor<String>,
        limit: Int,
    ): List<PublicPostItemDto>

    /** 글이 많은 순 */
    fun countTags(memberId: UUID): List<TagResponse>
}
