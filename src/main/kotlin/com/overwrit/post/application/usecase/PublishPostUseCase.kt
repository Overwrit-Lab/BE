package com.overwrit.post.application.usecase

import com.overwrit.global.MemberId
import com.overwrit.post.application.dto.PublishPostRequest
import com.overwrit.post.application.dto.PublishPostResponse
import com.overwrit.post.domain.entity.PostNotFoundException
import com.overwrit.post.domain.repository.PostRepository
import com.overwrit.post.domain.vo.PostId
import com.overwrit.post.domain.vo.Slug
import com.overwrit.post.domain.vo.Summary
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.util.UUID

/** 저장된 편집본을 공개본으로 만든다. 다시 발행할 때도 쓴다. */
@Service
class PublishPostUseCase(
    private val posts: PostRepository,
    private val clock: Clock,
) {
    @Transactional
    fun execute(
        memberId: UUID,
        postId: UUID,
        request: PublishPostRequest,
    ): PublishPostResponse {
        val author = MemberId(memberId)
        val post = posts.find(PostId(postId)) ?: throw PostNotFoundException()
        // 내용을 검사하기 전에 확인한다. 오류가 달라지면 남의 글이 있다는 사실이 드러난다.
        post.requireAuthor(author)
        val slug = request.slug?.let(Slug::of)
        val publication = post.publish(author, slug, Summary(request.summary), request.version, clock.instant())
        val saved = posts.publish(post, publication)
        return PublishPostResponse(
            version = saved.version,
            slug = checkNotNull(saved.slug).value,
            firstPublishedAt = checkNotNull(saved.firstPublishedAt),
            publishedAt = publication.publishedAt,
        )
    }
}
