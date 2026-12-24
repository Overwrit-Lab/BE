package com.overwrit.post.application.port

import com.overwrit.post.application.dto.PublicPostResponse
import java.util.UUID

interface PublicPostQuery {
    /** 공개 중인 글만 찾는다. */
    fun find(
        memberId: UUID,
        slug: String,
    ): PublicPostResponse?
}
