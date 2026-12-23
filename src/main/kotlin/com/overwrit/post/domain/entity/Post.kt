package com.overwrit.post.domain.entity

import com.overwrit.post.domain.vo.PostContent
import com.overwrit.post.domain.vo.PostId
import com.overwrit.post.domain.vo.PostKind
import com.overwrit.post.domain.vo.PostOrigin
import com.overwrit.post.domain.vo.PostStatus
import com.overwrit.post.domain.vo.Tags
import com.overwrit.post.domain.vo.Title
import com.overwrit.shared.DomainException
import com.overwrit.shared.MemberId
import java.time.Instant

class Post(
    val id: PostId,
    val authorId: MemberId,
    val origin: PostOrigin,
    val status: PostStatus,
    draft: PostDraft,
    /** 저장할 때마다 저장소가 올린다. */
    val version: Long,
    val createdAt: Instant,
    updatedAt: Instant,
    editedAt: Instant,
) {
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
        if (baseVersion != version) throw PostVersionConflictException()
        this.draft = draft
        editedAt = now
        updatedAt = now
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
