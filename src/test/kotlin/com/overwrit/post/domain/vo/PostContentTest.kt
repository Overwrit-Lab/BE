package com.overwrit.post.domain.vo

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import tools.jackson.databind.json.JsonMapper

class PostContentTest {
    /** FE의 /lab/editor 에서 'JSON으로 저장'으로 얻은 형식. 블록 형식이 바뀌면 다시 받는다. */
    @Test
    fun `FE 에디터가 저장한 모든 종류의 블록을 그대로 받는다`() {
        val saved = parse(javaClass.getResource("/post/editor-content.json")!!.readText())
        val blocks = saved["blocks"] as List<*>

        val content = PostContent.of(saved["schemaVersion"] as Int, blocks)

        assertThat(content.blocks).isEqualTo(blocks)
    }

    @Test
    fun `모르는 스키마 버전은 거부한다`() {
        assertThatThrownBy { PostContent.of(2, emptyList<Any>()) }
            .isInstanceOf(InvalidPostException::class.java)
            .hasMessageContaining("schemaVersion")
    }

    @Test
    fun `안쪽 블록이 잘못되면 그 위치를 알려준다`() {
        val wrong = heading(level = "7")

        assertRejected("""{"id":"a","type":"quote","props":{},"content":[],"children":[$wrong]}""")
            .hasMessageStartingWith("blocks[0].children[0].props.level")
    }

    @ParameterizedTest
    @ValueSource(
        strings = [
            """{"id":"a","type":"html","props":{},"content":"<script>","children":[]}""",
            """{"id":"a","type":"paragraph","props":{"onclick":"x"},"content":[],"children":[]}""",
            """{"id":"a","type":"paragraph","props":{},"content":[],"children":[],"html":"x"}""",
            """{"id":"a","type":"paragraph","props":{},"content":"글","children":[]}""",
            """{"id":"a","type":"paragraph","props":{},"content":[{"type":"html","text":"x"}],"children":[]}""",
            """{"id":"a","type":"paperCard","props":{"title":"제목만"},"children":[]}""",
            """{"id":"a","type":"mathBlock","props":{},"children":[]}""",
            """{"id":"a","type":"image","props":{"url":"","name":"","caption":""},"content":[],"children":[]}""",
        ],
    )
    fun `모르는 블록과 속성, 빠진 속성, 다른 타입의 값은 거부한다`(block: String) {
        assertRejected(block)
    }

    @ParameterizedTest
    @ValueSource(
        strings = [
            "javascript:alert(1)",
            " JavaScript:alert(1)",
            "java\\tscript:alert(1)",
            "data:image/png;base64,AAAA",
            "file:///etc/passwd",
        ],
    )
    fun `링크, 이미지, 카드에 허용하지 않은 주소가 있으면 거부한다`(url: String) {
        assertRejected(image(url))
        assertRejected(paperCard(url))
        assertRejected(
            """{"id":"a","type":"paragraph","props":{},"children":[],
               "content":[{"type":"link","href":"$url","content":[]}]}""",
        )
    }

    @ParameterizedTest
    @ValueSource(
        strings = [
            "",
            "https://example.com/a?b=c:d",
            "HTTP://example.com",
            "example.com/repo",
            "localhost:3000/a",
            "arXiv:1706.03762",
        ],
    )
    fun `웹 주소와 아직 다 쓰지 않은 주소는 받는다`(url: String) {
        assertThat(contentOf(image(url)).blocks).hasSize(1)
    }

    @Test
    fun `발행할 때는 본문이 있고 주소가 비었거나 웹 주소여야 한다`() {
        fun publish(blocks: String) = contentOf(blocks).requirePublishable()

        for (url in listOf("", "https://example.com/a", "HTTP://example.com", "mailto:a@example.com")) {
            publish(image(url))
        }
        for (url in listOf("example.com/repo", "localhost:3000/a", "//example.com", "https://", "h ttps://a.com")) {
            assertThatThrownBy { publish(quote(paperCard(url))) }
                .isInstanceOf(InvalidPostException::class.java)
                .hasMessageStartingWith("blocks[0].children[0].props.url")
        }
        assertThatThrownBy { publish("") }.isInstanceOf(InvalidPostException::class.java)
    }

    @ParameterizedTest
    @ValueSource(
        strings = [
            """{"id":"a","type":"quote","props":{"textColor":"red"},"content":[],"children":[]}""",
            """{"id":"a","type":"numberedListItem","props":{"start":-2},"content":[],"children":[]}""",
            """{"id":"a","type":"numberedListItem","props":{"start":99999999999},"content":[],"children":[]}""",
            """{"id":"a","type":"numberedListItem","props":{"start":null},"content":[],"children":[]}""",
        ],
    )
    fun `다른 곳에서 붙여넣은 색과 목록 번호 때문에 저장이 막히지 않는다`(block: String) {
        assertThat(contentOf(block).blocks).hasSize(1)
    }

    @Test
    fun `PostgreSQL이 저장하지 못하는 문자와 숫자는 거부한다`() {
        assertRejected(paperCard("https://example.com/\\u0000"))
        assertRejected(paperCard("https://example.com/\\ud83d"))
        assertRejected(
            """{"id":"a","type":"image","children":[],
               "props":{"url":"","name":"","caption":"","previewWidth":1e400}}""",
        )
    }

    @Test
    fun `블록 ID가 겹치면 거부한다`() {
        assertRejected("${heading("1")},${heading("2")}")
    }

    @Test
    fun `지나치게 깊은 본문은 거부한다`() {
        fun nested(depth: Int) =
            (1..depth).fold("") { child, i ->
                """{"id":"$i","type":"quote","props":{},"content":[],"children":[$child]}"""
            }

        assertThat(contentOf(nested(PostContent.MAX_DEPTH)).blocks).hasSize(1)
        assertRejected(nested(PostContent.MAX_DEPTH + 1))
    }

    @Test
    fun `1MB를 넘는 본문은 거부한다`() {
        fun code(bytes: Int) =
            """{"id":"a","type":"codeBlock","props":{"language":"text"},"children":[],
               "content":[{"type":"text","text":"${"가".repeat(bytes / 3)}","styles":{}}]}"""

        assertThat(contentOf(code(PostContent.MAX_BYTES - 1_000)).blocks).hasSize(1)
        assertRejected(code(PostContent.MAX_BYTES))
    }

    private fun heading(level: String) =
        """{"id":"h","type":"heading","props":{"level":$level},"content":[],"children":[]}"""

    private fun quote(child: String) = """{"id":"q","type":"quote","props":{},"content":[],"children":[$child]}"""

    private fun image(url: String) =
        """{"id":"a","type":"image","props":{"url":"$url","name":"","caption":""},"children":[]}"""

    private fun paperCard(url: String) =
        """{"id":"a","type":"paperCard","props":{"title":"","authors":"","url":"$url","license":""},"children":[]}"""

    private fun assertRejected(blocks: String) =
        assertThatThrownBy { contentOf(blocks) }.isInstanceOf(InvalidPostException::class.java)

    private fun contentOf(blocks: String) =
        PostContent.of(PostContent.SCHEMA_VERSION, parse("""{"blocks":[$blocks]}""")["blocks"] as List<*>)

    private fun parse(json: String): Map<*, *> = JsonMapper.builder().build().readValue(json, Map::class.java)
}
