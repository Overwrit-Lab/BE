package com.overwrit.post.domain.entity

import com.overwrit.global.DomainException
import com.overwrit.global.MemberId
import com.overwrit.post.domain.vo.InvalidPostException
import com.overwrit.post.domain.vo.PostContent
import com.overwrit.post.domain.vo.PostId
import com.overwrit.post.domain.vo.PostKind
import com.overwrit.post.domain.vo.PostOrigin
import com.overwrit.post.domain.vo.PostStatus
import com.overwrit.post.domain.vo.Slug
import com.overwrit.post.domain.vo.Summary
import com.overwrit.post.domain.vo.Tags
import com.overwrit.post.domain.vo.Title
import java.time.Instant

class Post(
    val id: PostId,
    val authorId: MemberId,
    val origin: PostOrigin,
    status: PostStatus,
    /** 첫 발행 때 정한다. 그 전에는 null */
    slug: Slug?,
    firstPublishedAt: Instant?,
    draft: PostDraft,
    /** 저장할 때마다 저장소가 올린다. */
    val version: Long,
    val createdAt: Instant,
    updatedAt: Instant,
    editedAt: Instant,
) {
    var status = status
        private set
    var slug = slug
        private set
    var firstPublishedAt = firstPublishedAt
        private set
    var draft = draft
        private set
    var updatedAt = updatedAt
        private set
    var editedAt = editedAt
        private set

    /** 남의 글이 있다는 사실도 드러내지 않는다. */
    fun requireAuthor(memberId: MemberId) {
        if (memberId != authorId) throw PostNotFoundException()
    }

    /** [baseVersion] 은 필자가 고치기 시작한 버전이다. */
    fun edit(
        editor: MemberId,
        draft: PostDraft,
        baseVersion: Long,
        now: Instant,
    ) {
        requireAuthor(editor)
        requireVersion(baseVersion)
        this.draft = draft
        editedAt = now
        updatedAt = now
    }

    /**
     * 편집본으로 만든 공개본을 돌려준다. [baseVersion] 은 필자가 보고 있는 버전이다.
     * [requestedSlug] 는 첫 발행에만 필요하고, 그 뒤에는 비우거나 같은 값이어야 한다.
     */
    fun publish(
        publisher: MemberId,
        requestedSlug: Slug?,
        summary: Summary,
        baseVersion: Long,
        now: Instant,
    ): PostPublication {
        requireAuthor(publisher)
        requireVersion(baseVersion)
        val fixedSlug = slug
        if (fixedSlug != null && requestedSlug != null && requestedSlug != fixedSlug) {
            throw InvalidPostException("slug", "발행한 글의 주소는 바꿀 수 없습니다")
        }
        val slug = fixedSlug ?: requestedSlug ?: throw InvalidPostException("slug", "발행하려면 주소가 있어야 합니다")
        val publication = PostPublication.of(draft, summary, now)

        this.slug = slug
        firstPublishedAt = firstPublishedAt ?: now
        status = PostStatus.PUBLISHED
        updatedAt = now
        return publication
    }

    fun unpublish(
        memberId: MemberId,
        now: Instant,
    ) {
        requireAuthor(memberId)
        if (status != PostStatus.PUBLISHED) throw PostNotPublishedException()
        status = PostStatus.PRIVATE
        updatedAt = now
    }

    private fun requireVersion(baseVersion: Long) {
        if (baseVersion != version) throw PostVersionConflictException()
    }

    override fun equals(other: Any?) = other is Post && other.id == id

    override fun hashCode() = id.hashCode()

    companion object {
        fun create(
            authorId: MemberId,
            kind: PostKind,
            origin: PostOrigin,
            now: Instant,
        ) = Post(
            id = PostId.generate(),
            authorId = authorId,
            origin = origin,
            status = PostStatus.DRAFT,
            slug = null,
            firstPublishedAt = null,
            draft = PostDraft(kind, Title(""), PostContent.EMPTY, Tags(emptyList()), aiUsage = null),
            version = 0,
            createdAt = now,
            updatedAt = now,
            editedAt = now,
        )
    }
}

class PostNotFoundException : DomainException(Kind.NOT_FOUND, "POST_NOT_FOUND", "글을 찾을 수 없습니다")

class PostVersionConflictException : DomainException(Kind.CONFLICT, "POST_VERSION_CONFLICT", "다른 화면에서 먼저 저장했습니다")

class PostNotPublishedException : DomainException(Kind.CONFLICT, "POST_NOT_PUBLISHED", "공개 중인 글이 아닙니다")

class PostSlugTakenException : DomainException(Kind.CONFLICT, "POST_SLUG_TAKEN", "이미 다른 글에 쓴 주소입니다")
