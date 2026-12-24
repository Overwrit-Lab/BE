package com.overwrit.post.application.usecase

import com.overwrit.post.application.dto.PublicPostResponse
import com.overwrit.post.application.port.PublicPostQuery
import com.overwrit.post.domain.entity.PostNotFoundException
import com.overwrit.post.domain.vo.Slug
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

/** 독자가 공개 글을 읽는다. */
@Service
class ReadPublicPostUseCase(
    private val publicPosts: PublicPostQuery,
) {
    @Transactional(readOnly = true)
    fun execute(
        memberId: UUID,
        slug: String,
    ): PublicPostResponse =
        Slug.orNull(slug)?.let { publicPosts.find(memberId, it.value) } ?: throw PostNotFoundException()
}
