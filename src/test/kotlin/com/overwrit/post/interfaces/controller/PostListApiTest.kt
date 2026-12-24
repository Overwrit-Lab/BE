package com.overwrit.post.interfaces.controller

import com.overwrit.LoggedInRequests
import com.overwrit.post.application.dto.CreatePostRequest
import com.overwrit.post.application.dto.PostContentDto
import com.overwrit.post.application.dto.PublishPostRequest
import com.overwrit.post.application.dto.SavePostRequest
import com.overwrit.post.application.usecase.CreatePostUseCase
import com.overwrit.post.application.usecase.PublishPostUseCase
import com.overwrit.post.application.usecase.SavePostUseCase
import com.overwrit.post.application.usecase.UnpublishPostUseCase
import com.overwrit.post.domain.vo.AiUsage
import com.overwrit.post.domain.vo.PostKind
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.context.annotation.Import
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.test.web.servlet.assertj.MockMvcTester
import org.springframework.test.web.servlet.assertj.MvcTestResult
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper
import java.util.UUID

@SpringBootTest
@AutoConfigureMockMvc
@Import(LoggedInRequests::class)
class PostListApiTest(
    @Autowired private val mvc: MockMvcTester,
    @Autowired private val json: JsonMapper,
    @Autowired private val createPost: CreatePostUseCase,
    @Autowired private val savePost: SavePostUseCase,
    @Autowired private val publishPost: PublishPostUseCase,
    @Autowired private val unpublishPost: UnpublishPostUseCase,
    @Autowired private val jdbc: JdbcTemplate,
) {
    private val author = UUID.randomUUID()

    @Test
    fun `공개 목록과 태그에는 공개 중인 글의 발행한 내용만 나온다`() {
        draft("초안", "비밀")
        unpublishPost.execute(author, publish("내린-글", "비밀").first)
        val (edited, version) = publish("첫-글", "kotlin", "db")
        publish("둘째-글", "kotlin")
        save(edited, version, "발행하지 않은 제목", "비밀")
        publish("남의-글", "kotlin", memberId = UUID.randomUUID())

        val all = publicList()
        assertThat(all["items"].toList().map { it["title"].asString() }).containsExactlyInAnyOrder("둘째-글", "첫-글")
        assertThat(
            all["items"].toList().flatMap { post ->
                post["tags"].toList().map { it.asString() }
            },
        ).doesNotContain("비밀")
        assertThat(all["nextCursor"].isNull).isTrue()
        assertThat(publicList("db")["items"].toList().map { it["slug"].asString() }).containsExactly("첫-글")
        assertThat(publicList("비밀")["items"]).isEmpty()

        val tags = get("/api/v1/members/$author/tags").body()
        assertThat(tags.toString())
            .isEqualTo("""[{"name":"kotlin","postCount":2},{"name":"db","postCount":1}]""")
    }

    @Test
    fun `발행 시각이 같은 글이 있어도 다음 쪽에서 빠지거나 겹치지 않는다`() {
        val slugs = List(PAGE_SIZE + 5) { "글-$it".also { slug -> publish(slug) } }
        // 앞의 세 글은 더 일찍, 나머지는 같은 시각에 발행한 것으로 만든다.
        jdbc.update("UPDATE posts SET first_published_at = '2026-01-02T00:00:00Z' WHERE author_id = ?", author)
        for ((day, slug) in slugs.take(3).withIndex()) {
            jdbc.update(
                "UPDATE posts SET first_published_at = make_timestamptz(2025, 1, ?, 0, 0, 0) WHERE author_id = ? AND slug = ?",
                day + 1,
                author,
                slug,
            )
        }

        val pages = pages("/api/v1/members/$author/posts")

        assertThat(pages.map { it.size }).containsExactly(PAGE_SIZE, 5)
        val seen = pages.flatten().map { it["slug"].asString() }
        assertThat(seen).containsExactlyInAnyOrderElementsOf(slugs)
        assertThat(seen.takeLast(3)).containsExactly("글-2", "글-1", "글-0")
    }

    @Test
    fun `내 글 목록에는 초안과 비공개 글까지 최근에 고친 순으로 나오고 남의 글은 없다`() {
        val me = LoggedInRequests.MEMBER_ID
        val unpublished = publish("내린-글-${UUID.randomUUID()}", memberId = me).first
        unpublishPost.execute(me, unpublished)
        val drafts = List(PAGE_SIZE) { createPost.execute(me, CreatePostRequest(PostKind.DEV)).id }
        val others = createPost.execute(author, CreatePostRequest(PostKind.DEV)).id
        jdbc.update("UPDATE posts SET edited_at = '2100-01-01T00:00:00Z' WHERE id = ?", drafts.first())

        val posts = pages("/api/v1/members/me/posts").flatten()

        val ids = posts.map { UUID.fromString(it["id"].asString()) }
        assertThat(ids).doesNotHaveDuplicates().containsAll(drafts + unpublished).doesNotContain(others)
        assertThat(ids.first()).isEqualTo(drafts.first())
        assertThat(posts.first()["publication"].isNull).isTrue()
        val privatePost = posts[ids.indexOf(unpublished)]
        assertThat(privatePost["status"].asString()).isEqualTo("PRIVATE")
        assertThat(privatePost["publication"]["slug"].asString()).startsWith("내린-글")
        jdbc.update("DELETE FROM posts WHERE id = ?", drafts.first())
    }

    @Test
    fun `읽을 수 없는 cursor와 태그는 400으로 거부한다`() {
        val badCursors =
            listOf(
                "",
                "x",
                "2026-01-01T00:00:00Z",
                "2026-01-01T00:00:00Z_",
                "+999999999-01-01T00:00:00Z_a",
                "-9999-01-01T00:00:00Z_a",
            )
        for (cursor in badCursors) {
            assertInvalid(get("/api/v1/members/$author/posts?cursor={cursor}", cursor))
            assertInvalid(get("/api/v1/members/me/posts?cursor={cursor}", cursor))
        }
        assertInvalid(get("/api/v1/members/$author/posts?cursor={cursor}", "2026-01-01T00:00:00Z_a\u0000"))
        assertInvalid(get("/api/v1/members/me/posts?cursor={cursor}", "2026-01-01T00:00:00Z_not-a-uuid"))
        assertInvalid(get("/api/v1/members/$author/posts?tag={tag}", "a\u0000"))
    }

    private fun draft(
        title: String,
        vararg tags: String,
        memberId: UUID = author,
    ): Pair<UUID, Long> {
        val id = createPost.execute(memberId, CreatePostRequest(PostKind.DEV)).id
        return id to save(id, 0, title, *tags, memberId = memberId)
    }

    private fun save(
        id: UUID,
        version: Long,
        title: String,
        vararg tags: String,
        memberId: UUID = author,
    ): Long =
        savePost
            .execute(
                memberId,
                id,
                SavePostRequest(version, PostKind.DEV, title, PARAGRAPH, tags.toList(), AiUsage.NONE),
            ).version

    /** 제목과 주소가 같은 글을 발행하고 ID와 버전을 돌려준다. */
    private fun publish(
        slug: String,
        vararg tags: String,
        memberId: UUID = author,
    ): Pair<UUID, Long> {
        val (id, version) = draft(slug, *tags, memberId = memberId)
        return id to publishPost.execute(memberId, id, PublishPostRequest(version, slug, "요약")).version
    }

    private fun publicList(tag: String? = null): JsonNode {
        val path = "/api/v1/members/$author/posts"
        return (if (tag == null) get(path) else get("$path?tag={tag}", tag)).body()
    }

    /** nextCursor를 따라 끝까지 읽는다. */
    private fun pages(path: String): List<List<JsonNode>> =
        generateSequence(get(path).body()) { page ->
            page["nextCursor"].takeUnless { it.isNull }?.let { get("$path?cursor={cursor}", it.asString()).body() }
        }.map { it["items"].toList() }.take(MAX_PAGES).toList()

    private fun get(
        uri: String,
        vararg variables: Any,
    ): MvcTestResult = mvc.get().uri(uri, *variables).exchange()

    private fun MvcTestResult.body(): JsonNode {
        assertThat(this).hasStatusOk()
        return json.readTree(response.contentAsByteArray)
    }

    private fun assertInvalid(result: MvcTestResult) {
        assertThat(result).hasStatus(400)
        assertThat(json.readTree(result.response.contentAsByteArray)["code"].asString()).isEqualTo("POST_INVALID")
    }

    private companion object {
        const val PAGE_SIZE = 20
        const val MAX_PAGES = 100
        val PARAGRAPH =
            PostContentDto(
                1,
                listOf(
                    mapOf(
                        "id" to "a",
                        "type" to "paragraph",
                        "props" to emptyMap<String, Any>(),
                        "content" to emptyList<Any>(),
                        "children" to emptyList<Any>(),
                    ),
                ),
            )
    }
}
