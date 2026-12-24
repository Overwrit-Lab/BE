package com.overwrit.post.application.usecase

import com.overwrit.global.MemberId
import com.overwrit.post.application.dto.UnpublishPostResponse
import com.overwrit.post.domain.entity.PostNotFoundException
import com.overwrit.post.domain.repository.PostRepository
import com.overwrit.post.domain.vo.PostId
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.util.UUID

@Service
class UnpublishPostUseCase(
    private val posts: PostRepository,
    private val clock: Clock,
) {
    @Transactional
    fun execute(
        memberId: UUID,
        postId: UUID,
    ): UnpublishPostResponse {
        val post = posts.find(PostId(postId)) ?: throw PostNotFoundException()
        post.unpublish(MemberId(memberId), clock.instant())
        return UnpublishPostResponse(posts.save(post).version)
    }
}
