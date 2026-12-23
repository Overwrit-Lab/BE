package com.overwrit.post.application.usecase

import com.overwrit.post.application.dto.SavePostRequest
import com.overwrit.post.application.dto.SavePostResponse
import com.overwrit.post.application.dto.toDraft
import com.overwrit.post.domain.entity.PostNotFoundException
import com.overwrit.post.domain.repository.PostRepository
import com.overwrit.post.domain.vo.PostId
import com.overwrit.shared.MemberId
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.util.UUID

@Service
class SavePostUseCase(
    private val posts: PostRepository,
    private val clock: Clock,
) {
    @Transactional
    fun execute(
        memberId: UUID,
        postId: UUID,
        request: SavePostRequest,
    ): SavePostResponse {
        val post = posts.find(PostId(postId)) ?: throw PostNotFoundException()
        // 내용을 검사하기 전에 확인한다. 오류가 달라지면 남의 글이 있다는 사실이 드러난다.
        post.requireAuthor(MemberId(memberId))
        post.edit(MemberId(memberId), request.toDraft(), request.version, clock.instant())
        val saved = posts.save(post)
        return SavePostResponse(saved.version, saved.editedAt)
    }
}
