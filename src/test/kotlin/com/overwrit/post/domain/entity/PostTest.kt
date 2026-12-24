package com.overwrit.post.domain.entity

import com.overwrit.global.MemberId
import com.overwrit.post.domain.vo.AiUsage
import com.overwrit.post.domain.vo.PostContent
import com.overwrit.post.domain.vo.PostKind
import com.overwrit.post.domain.vo.PostOrigin
import com.overwrit.post.domain.vo.Tags
import com.overwrit.post.domain.vo.Title
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import java.time.Instant
import java.util.UUID

class PostTest {
    private val author = MemberId(UUID.randomUUID())
    private val createdAt = Instant.parse("2026-01-01T00:00:00Z")
    private val editedAt = createdAt.plusSeconds(60)
    private val post = Post.create(author, PostKind.DEV, PostOrigin.WRITTEN, createdAt)
    private val changed =
        PostDraft(PostKind.PAPER, Title("고친 제목"), PostContent.EMPTY, Tags(listOf("kotlin")), AiUsage.NONE)

    @Test
    fun `작성자가 저장하면 내용과 고친 시각이 바뀐다`() {
        post.edit(author, changed, baseVersion = post.version, now = editedAt)

        assertThat(post.draft).isEqualTo(changed)
        assertThat(post.editedAt).isEqualTo(editedAt)
    }

    @Test
    fun `남의 글은 없는 글처럼 거부한다`() {
        val other = MemberId(UUID.randomUUID())

        assertThatThrownBy { post.edit(other, changed, post.version, editedAt) }
            .isInstanceOf(PostNotFoundException::class.java)
        assertThatThrownBy { post.requireAuthor(other) }
            .isInstanceOf(PostNotFoundException::class.java)
    }

    @Test
    fun `읽은 뒤에 다른 화면에서 저장했으면 덮어쓰지 않는다`() {
        val before = post.draft

        assertThatThrownBy { post.edit(author, changed, baseVersion = post.version - 1, now = editedAt) }
            .isInstanceOf(PostVersionConflictException::class.java)
        assertThat(post.draft).isEqualTo(before)
    }
}
