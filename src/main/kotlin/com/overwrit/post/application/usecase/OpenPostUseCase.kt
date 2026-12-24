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
        // 글을 읽은 직후에 첫 발행이 끝날 수 있다. 읽은 글이 초안이면 공개본을 찾지 않는다.
        val publication = post.slug?.let { posts.findPublication(post.id) }
        return post.toResponse(publication)
    }
}
