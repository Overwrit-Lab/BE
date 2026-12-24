package com.overwrit.post.application.usecase

import com.overwrit.global.MemberId
import com.overwrit.post.application.dto.CreatePostRequest
import com.overwrit.post.application.dto.PostResponse
import com.overwrit.post.application.dto.toResponse
import com.overwrit.post.domain.entity.Post
import com.overwrit.post.domain.repository.PostRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.util.UUID

@Service
class CreatePostUseCase(
    private val posts: PostRepository,
    private val clock: Clock,
) {
    @Transactional
    fun execute(
        memberId: UUID,
        request: CreatePostRequest,
    ): PostResponse =
        posts
            .save(Post.create(MemberId(memberId), request.kind, request.origin, clock.instant()))
            .toResponse()
}
