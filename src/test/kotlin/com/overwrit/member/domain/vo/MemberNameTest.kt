package com.overwrit.member.domain.vo

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

class MemberNameTest {
    @Test
    fun `이름은 앞뒤 공백을 지우고 NFC로 맞춘다`() {
        assertThat(MemberName.of("  가상 회원 ").value).isEqualTo("가상 회원")
        assertThat(MemberName.of("\u1100\u1161").value).isEqualTo("가")
    }

    @Test
    fun `비었거나 너무 길거나 보이지 않는 이름은 거부한다`() {
        assertThat(MemberName.of("😀".repeat(30)).value).hasSize(60)
        for (name in listOf("", " ", "\u3164", "\u200B", "가".repeat(31), "줄\n바꿈", "a\u0000", "\uD83D")) {
            assertThatThrownBy { MemberName.of(name) }.isInstanceOf(InvalidMemberException::class.java)
        }
    }

    @Test
    fun `서비스가 준 이름은 쓸 수 있는 첫 값을 고르고 길면 자른다`() {
        assertThat(MemberName.fromProfile(null, "  ", "gildong").value).isEqualTo("gildong")
        assertThat(MemberName.fromProfile("\u3164", null).value).isEqualTo("새 회원")
        assertThat(MemberName.fromProfile("홍\n길동\u0000").value).isEqualTo("홍길동")
        assertThat(MemberName.fromProfile("a".repeat(29) + "😀😀").value).isEqualTo("a".repeat(29) + "😀")
        assertThat(MemberName.fromProfile("a".repeat(29) + " bc").value).isEqualTo("a".repeat(29))
    }
}
