package com.overwrit.post.application.usecase

import com.overwrit.global.MemberId
import com.overwrit.post.application.dto.PostResponse
import com.overwrit.post.application.dto.toResponse
import com.overwrit.post.domain.entity.PostNotFoundException
import com.overwrit.post.domain.repository.PostRepository
import com.overwrit.post.domain.vo.PostId
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

/** 작성자가 편집본을 연다. */
@Service
class OpenPostUseCase(
    private val posts: PostRepository,
) {
    @Transactional(readOnly = true)
    fun execute(
        memberId: UUID,
        postId: UUID,
    ): PostResponse {
        val post = posts.find(PostId(postId)) ?: throw PostNotFoundException()
        post.requireAuthor(MemberId(memberId))
        return post.toResponse()
    }
}
