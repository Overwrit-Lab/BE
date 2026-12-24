package com.overwrit.post.domain.vo

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.text.Normalizer

class SlugTest {
    @Test
    fun `같아 보이는 주소는 같은 값이 된다`() {
        val decomposed = Normalizer.normalize("Kotlin-시작-2", Normalizer.Form.NFD)

        assertThat(Slug.of(decomposed)).isEqualTo(Slug.of("kotlin-시작-2"))
    }

    @ParameterizedTest
    @ValueSource(strings = ["", " ", "a b", "a/b", "..", "a?b", "-a", "a-", "a--b", "a\u0000", "\u3164", "글\uFE0F"])
    fun `경로로 쓰기 어려운 주소는 거부한다`(text: String) {
        assertThatThrownBy { Slug.of(text) }.isInstanceOf(InvalidPostException::class.java)
    }

    @Test
    fun `주소는 200자까지 받는다`() {
        assertThat(Slug.orNull("가".repeat(200))).isNotNull()
        assertThat(Slug.orNull("가".repeat(201))).isNull()
    }
}
