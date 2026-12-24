package com.overwrit.post.application.usecase

import com.overwrit.post.application.dto.TagResponse
import com.overwrit.post.application.port.PublicPostQuery
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

/** 독자가 블로그에 어떤 태그가 있는지 본다. */
@Service
class ListTagsUseCase(
    private val publicPosts: PublicPostQuery,
) {
    @Transactional(readOnly = true)
    fun execute(memberId: UUID): List<TagResponse> = publicPosts.countTags(memberId)
}
