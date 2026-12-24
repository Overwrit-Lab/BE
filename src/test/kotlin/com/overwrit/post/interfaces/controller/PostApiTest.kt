package com.overwrit.post.interfaces.controller

import com.overwrit.LoggedInRequests
import com.overwrit.post.application.dto.CreatePostRequest
import com.overwrit.post.application.usecase.CreatePostUseCase
import com.overwrit.post.domain.vo.PostKind
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.assertj.MockMvcTester
import org.springframework.test.web.servlet.assertj.MvcTestResult
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper
import java.util.UUID
import java.util.concurrent.Callable
import java.util.concurrent.Executors

@SpringBootTest
@AutoConfigureMockMvc
@Import(LoggedInRequests::class)
class PostApiTest(
    @Autowired private val mvc: MockMvcTester,
    @Autowired private val json: JsonMapper,
    @Autowired private val createPost: CreatePostUseCase,
) {
    private val editorContent = javaClass.getResource("/post/editor-content.json")!!.readText()

    @Test
    fun `저장한 초안을 다시 열면 에디터의 본문이 그대로 돌아온다`() {
        val id = createDraft()

        val saved = save(id, version = 0, content = editorContent)
        val opened = mvc.get().uri("/api/v1/posts/$id").exchange()

        assertThat(saved).hasStatusOk()
        assertThat(opened).hasStatusOk()
        assertThat(opened.body()["content"]).isEqualTo(json.readTree(editorContent))
        assertThat(opened.body()["title"].asString()).isEqualTo("제목")
        assertThat(opened.body()["kind"].asString()).isEqualTo("PAPER")
        assertThat(opened.body()["tags"].toString()).isEqualTo("""["kotlin"]""")
        assertThat(opened.body()["aiUsage"].asString()).isEqualTo("NONE")
        assertThat(opened.body()["version"]).isEqualTo(saved.body()["version"])
        assertThat(opened.body()["editedAt"]).isEqualTo(saved.body()["editedAt"])
    }

    @Test
    fun `남의 초안은 열거나 저장할 수 없고 없는 글과 똑같이 응답한다`() {
        val othersPost = createPost.execute(UUID.randomUUID(), CreatePostRequest(PostKind.DEV)).id

        for (id in listOf(othersPost, UUID.randomUUID())) {
            assertError(mvc.get().uri("/api/v1/posts/$id").exchange(), 404, "POST_NOT_FOUND")
            assertError(save(id, version = 0), 404, "POST_NOT_FOUND")
            assertError(save(id, version = 0, content = INVALID_CONTENT), 404, "POST_NOT_FOUND")
        }
    }

    @Test
    fun `같은 버전에서 동시에 저장하면 하나만 성공한다`() {
        val id = createDraft()

        val results =
            Executors.newFixedThreadPool(4).use { pool ->
                pool.invokeAll(List(4) { Callable { save(id, version = 0) } }).map { it.get() }
            }

        assertThat(results.map { it.response.status }).containsExactlyInAnyOrder(200, 409, 409, 409)
        assertError(results.first { it.response.status == 409 }, 409, "POST_VERSION_CONFLICT")
    }

    @Test
    fun `잘못된 본문과 요청은 이유를 구분할 수 있는 코드로 거부한다`() {
        val id = createDraft()

        assertError(save(id, version = 0, content = INVALID_CONTENT), 400, "POST_INVALID")
        val withoutAiUsage =
            """{"version":0,"kind":"DEV","title":"","content":{"schemaVersion":1,"blocks":[]},"tags":[]}"""
        assertError(put(id, withoutAiUsage), 400, "INVALID_REQUEST")
        assertError(mvc.get().uri("/api/v1/nothing").exchange(), 404, "NOT_FOUND")
        assertError(mvc.delete().uri("/api/v1/posts").exchange(), 405, "METHOD_NOT_ALLOWED")
    }

    @Test
    fun `독자는 발행한 내용만 보고, 비공개로 돌리면 볼 수 없다`() {
        val id = createDraft()
        val slug = "글-$id"
        save(id, version = 0, content = editorContent)
        assertError(read(slug), 404, "POST_NOT_FOUND")

        val published = publish(id, version = 1, slug = slug)
        assertThat(published).hasStatusOk()
        val version = published.body()["version"].asLong()
        val edited = save(id, version, title = "발행하지 않은 제목", kind = "DEV")
        assertThat(edited).hasStatusOk()

        val seen = read(slug)
        assertThat(seen).hasStatusOk()
        assertThat(seen.body()["title"].asString()).isEqualTo("제목")
        assertError(read(slug, memberId = UUID.randomUUID()), 404, "POST_NOT_FOUND")
        assertThat(seen.body()["kind"].asString()).isEqualTo("PAPER")
        assertThat(seen.body()["summary"].asString()).isEqualTo("요약")
        assertThat(seen.body()["content"]).isEqualTo(json.readTree(editorContent))
        assertThat(seen.body()["firstPublishedAt"]).isEqualTo(published.body()["firstPublishedAt"])
        val opened =
            mvc
                .get()
                .uri("/api/v1/posts/$id")
                .exchange()
                .body()
        assertThat(opened["title"].asString()).isEqualTo("발행하지 않은 제목")
        assertThat(opened["publication"]["slug"].asString()).isEqualTo(slug)

        assertThat(unpublish(id)).hasStatusOk()
        assertError(read(slug), 404, "POST_NOT_FOUND")
    }

    @Test
    fun `다시 발행하면 공개본이 바뀌고 첫 발행 시각은 그대로다`() {
        val id = createDraft()
        val slug = "글-$id"
        save(id, version = 0, content = PARAGRAPH)
        val first = publish(id, version = 1, slug = slug).body()
        val edited = save(id, first["version"].asLong(), content = PARAGRAPH, title = "고친 제목").body()

        val second = publish(id, edited["version"].asLong(), slug = null)

        assertThat(second).hasStatusOk()
        assertThat(second.body()["firstPublishedAt"]).isEqualTo(first["firstPublishedAt"])
        assertThat(read(slug).body()["title"].asString()).isEqualTo("고친 제목")
    }

    @Test
    fun `이미 쓴 주소로는 발행할 수 없다`() {
        val slug = "글-${UUID.randomUUID()}"
        val (first, second) = List(2) { createDraft().also { save(it, version = 0, content = PARAGRAPH) } }

        assertThat(publish(first, version = 1, slug = slug)).hasStatusOk()

        assertError(publish(second, version = 1, slug = slug.uppercase()), 409, "POST_SLUG_TAKEN")
        assertThat(publish(second, version = 1, slug = "$slug-2")).hasStatusOk()
    }

    @Test
    fun `남의 글은 발행하거나 내릴 수 없고 없는 글과 똑같이 응답한다`() {
        val othersPost = createPost.execute(UUID.randomUUID(), CreatePostRequest(PostKind.DEV)).id

        for (id in listOf(othersPost, UUID.randomUUID())) {
            assertError(publish(id, version = 0, slug = "잘못된 주소"), 404, "POST_NOT_FOUND")
            assertError(unpublish(id), 404, "POST_NOT_FOUND")
        }
    }

    private fun createDraft(): UUID {
        val created =
            mvc
                .post()
                .uri("/api/v1/posts")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"kind":"DEV"}""")
                .exchange()
        assertThat(created).hasStatus(201)
        return UUID.fromString(created.body()["id"].asString())
    }

    private fun save(
        id: UUID,
        version: Long,
        content: String = """{"schemaVersion":1,"blocks":[]}""",
        title: String = "제목",
        kind: String = "PAPER",
    ) = put(
        id,
        """{"version":$version,"kind":"$kind","title":"$title","content":$content,"tags":["kotlin"],"aiUsage":"NONE"}""",
    )

    private fun publish(
        id: UUID,
        version: Long,
        slug: String?,
    ): MvcTestResult =
        mvc
            .post()
            .uri("/api/v1/posts/$id/publish")
            .contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsString(mapOf("version" to version, "slug" to slug, "summary" to "요약")))
            .exchange()

    private fun unpublish(id: UUID): MvcTestResult = mvc.post().uri("/api/v1/posts/$id/unpublish").exchange()

    private fun read(
        slug: String,
        memberId: UUID = LoggedInRequests.MEMBER_ID,
    ): MvcTestResult = mvc.get().uri("/api/v1/members/{memberId}/posts/{slug}", memberId, slug).exchange()

    private fun put(
        id: UUID,
        body: String,
    ): MvcTestResult =
        mvc
            .put()
            .uri("/api/v1/posts/$id")
            .contentType(MediaType.APPLICATION_JSON)
            .content(body)
            .exchange()

    private fun MvcTestResult.body(): JsonNode = json.readTree(response.contentAsByteArray)

    private fun assertError(
        result: MvcTestResult,
        status: Int,
        code: String,
    ) {
        assertThat(result).hasStatus(status)
        assertThat(result.body()["code"].asString()).isEqualTo(code)
    }

    private companion object {
        const val PARAGRAPH =
            """{"schemaVersion":1,"blocks":[
               {"id":"a","type":"paragraph","props":{},"content":[],"children":[]}]}"""
        const val INVALID_CONTENT = """{"schemaVersion":9,"blocks":[]}"""
    }
}
