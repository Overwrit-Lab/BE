package com.overwrit.post.domain.vo

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

class TitleAndTagsTest {
    @Test
    fun `제목은 이모지도 한 글자로 세어 200자까지 받는다`() {
        assertThat(Title("😀".repeat(200)).value).isNotEmpty()
        assertInvalid { Title("가".repeat(201)) }
        assertInvalid { Title("제목\u0000") }
    }

    @Test
    fun `태그는 겹치지 않게 30자씩 10개까지 받는다`() {
        assertThat(Tags(List(10) { "태그$it" }).values).hasSize(10)
        assertInvalid { Tags(List(11) { "태그$it" }) }
        assertInvalid { Tags(listOf("kotlin", "kotlin")) }
        assertInvalid { Tags(listOf(" ")) }
        assertInvalid { Tags(listOf("가".repeat(31))) }
    }

    @Test
    fun `같아 보이는 태그는 하나로 맞춘다`() {
        assertThat(Tags.of(listOf(" Kotlin ", "\u1100\u1161")).values).containsExactly("Kotlin", "가")
        assertInvalid { Tags.of(listOf("kotlin", "kotlin ")) }
    }

    private fun assertInvalid(create: () -> Any) {
        assertThatThrownBy { create() }.isInstanceOf(InvalidPostException::class.java)
    }
}
