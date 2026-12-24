package com.overwrit.post.domain.entity

import com.overwrit.global.MemberId
import com.overwrit.post.domain.vo.AiUsage
import com.overwrit.post.domain.vo.InvalidPostException
import com.overwrit.post.domain.vo.PostContent
import com.overwrit.post.domain.vo.PostKind
import com.overwrit.post.domain.vo.PostOrigin
import com.overwrit.post.domain.vo.PostStatus
import com.overwrit.post.domain.vo.Slug
import com.overwrit.post.domain.vo.Summary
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
    private val publishable = changed.copy(content = PostContent.of(PostContent.SCHEMA_VERSION, listOf(PARAGRAPH)))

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

    @Test
    fun `다시 발행해도 주소와 첫 발행 시각은 바뀌지 않는다`() {
        post.edit(author, publishable, post.version, editedAt)

        val first = publish(Slug.of("first"), now = editedAt)
        post.unpublish(author, editedAt.plusSeconds(1))
        assertThat(post.status).isEqualTo(PostStatus.PRIVATE)
        val second = publish(slug = null, now = editedAt.plusSeconds(2))

        assertThat(post.status).isEqualTo(PostStatus.PUBLISHED)
        assertThat(post.slug).isEqualTo(Slug.of("first"))
        assertThat(post.firstPublishedAt).isEqualTo(first.publishedAt)
        assertThat(second.publishedAt).isEqualTo(editedAt.plusSeconds(2))
        assertInvalid { publish(Slug.of("second")) }
    }

    @Test
    fun `제목, 본문, AI 사용 표시, 주소가 모두 있어야 발행한다`() {
        val incomplete =
            listOf(
                publishable.copy(title = Title(" ")),
                publishable.copy(content = PostContent.EMPTY),
                publishable.copy(aiUsage = null),
            )
        for (draft in incomplete) {
            post.edit(author, draft, post.version, editedAt)
            assertInvalid { publish(Slug.of("first")) }
        }
        post.edit(author, publishable, post.version, editedAt)
        assertInvalid { publish(slug = null) }

        assertThat(post.status).isEqualTo(PostStatus.DRAFT)
        assertThat(post.slug).isNull()
    }

    @Test
    fun `남이 발행하거나 내릴 수 없고, 보고 있던 버전이 아니면 발행하지 않는다`() {
        val other = MemberId(UUID.randomUUID())
        post.edit(author, publishable, post.version, editedAt)

        assertThatThrownBy { post.publish(other, Slug.of("first"), Summary(""), post.version, editedAt) }
            .isInstanceOf(PostNotFoundException::class.java)
        assertThatThrownBy { post.publish(author, Slug.of("first"), Summary(""), post.version - 1, editedAt) }
            .isInstanceOf(PostVersionConflictException::class.java)
        publish(Slug.of("first"))
        assertThatThrownBy { post.unpublish(other, editedAt) }
            .isInstanceOf(PostNotFoundException::class.java)
    }

    @Test
    fun `공개 중인 글만 비공개로 돌린다`() {
        assertThatThrownBy { post.unpublish(author, editedAt) }
            .isInstanceOf(PostNotPublishedException::class.java)
    }

    private fun publish(
        slug: Slug?,
        now: Instant = editedAt,
    ) = post.publish(author, slug, Summary("요약"), post.version, now)

    private fun assertInvalid(action: () -> Any) {
        assertThatThrownBy { action() }.isInstanceOf(InvalidPostException::class.java)
    }

    private companion object {
        val PARAGRAPH =
            mapOf(
                "id" to "a",
                "type" to "paragraph",
                "props" to emptyMap<String, Any>(),
                "content" to emptyList<Any>(),
                "children" to emptyList<Any>(),
            )
    }
}
