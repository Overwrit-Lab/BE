package com.overwrit.post.application.port

import com.overwrit.post.application.dto.MyPostItemDto
import com.overwrit.post.application.dto.PageCursor
import java.util.UUID

interface MyPostQuery {
    /** 상태와 관계없이 최근에 고친 순으로, [after] 다음 글부터 찾는다. */
    fun list(
        memberId: UUID,
        after: PageCursor<UUID>,
        limit: Int,
    ): List<MyPostItemDto>
}
