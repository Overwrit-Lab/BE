package com.overwrit.post.interfaces.controller

import com.overwrit.post.application.dto.CreatePostRequest
import com.overwrit.post.application.usecase.CreatePostUseCase
import com.overwrit.post.domain.vo.PostKind
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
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
    ) = put(
        id,
        """{"version":$version,"kind":"PAPER","title":"제목","content":$content,"tags":["kotlin"],"aiUsage":"NONE"}""",
    )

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
        const val INVALID_CONTENT = """{"schemaVersion":9,"blocks":[]}"""
    }
}
