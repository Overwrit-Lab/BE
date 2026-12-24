package com.overwrit.post.domain.vo

import com.overwrit.global.lengthOf
import java.text.Normalizer
import java.util.Locale

/** 글 주소. 같아 보이는 주소가 둘 생기지 않게 소문자와 NFC로 맞춘다. */
@JvmInline
value class Slug private constructor(
    val value: String,
) {
    companion object {
        private const val MAX_LENGTH = 200

        // 글자로 분류되지만 화면에 보이지 않는 문자. 빈 주소나 같아 보이는 주소가 생기지 않게 막는다.
        private const val INVISIBLE =
            "\\u034F\\u115F\\u1160\\u3164\\uFFA0\\u17B4\\u17B5\\u180B-\\u180F\\uFE00-\\uFE0F\\x{E0100}-\\x{E01EF}"
        private const val LETTERS = "[\\p{L}\\p{M}\\p{N}&&[^$INVISIBLE]]+"
        private val FORMAT = Regex("$LETTERS(-$LETTERS)*")

        fun of(text: String): Slug =
            orNull(text) ?: throw InvalidPostException("slug", "글자와 숫자를 -로 이어 1~${MAX_LENGTH}자로 써야 합니다")

        /** 주소로 쓸 수 없는 글자면 null */
        fun orNull(text: String): Slug? =
            Normalizer
                .normalize(text.lowercase(Locale.ROOT), Normalizer.Form.NFC)
                .takeIf { lengthOf(it) <= MAX_LENGTH && FORMAT.matches(it) }
                ?.let(::Slug)
    }
}
