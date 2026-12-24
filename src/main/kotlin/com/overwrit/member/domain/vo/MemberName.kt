package com.overwrit.member.domain.vo

import com.overwrit.global.isStorable
import com.overwrit.global.lengthOf
import java.text.Normalizer

/** 블로그에 필자로 보이는 이름 */
@JvmInline
value class MemberName private constructor(
    val value: String,
) {
    companion object {
        private const val MAX_LENGTH = 30
        private const val DEFAULT = "새 회원"

        // 글자로 분류되지만 화면에 보이지 않는 한글 채움 문자는 뺀다.
        private val VISIBLE = Regex("[\\p{L}\\p{N}\\p{P}\\p{S}&&[^\\u115F\\u1160\\u3164\\uFFA0]]")

        fun of(text: String): MemberName {
            val name = normalize(text)
            if (!isStorable(name) || name.any(Char::isISOControl)) {
                throw InvalidMemberException("name", "쓸 수 없는 문자가 있습니다")
            }
            if (!VISIBLE.containsMatchIn(name) || lengthOf(name) > MAX_LENGTH) {
                throw InvalidMemberException("name", "1~${MAX_LENGTH}자여야 합니다")
            }
            return MemberName(name)
        }

        /** 로그인 서비스가 준 값 중 쓸 수 있는 첫 값을 고른다. 로그인이 이름 때문에 실패하지 않게 고쳐서 받는다. */
        fun fromProfile(vararg candidates: String?): MemberName =
            candidates
                .filterNotNull()
                .map { candidate -> truncate(normalize(candidate.filterNot(Char::isISOControl))) }
                .firstOrNull { isStorable(it) && VISIBLE.containsMatchIn(it) }
                .let { MemberName(it ?: DEFAULT) }

        /** 저장된 이름은 다시 검사하지 않는다. */
        fun restore(value: String) = MemberName(value)

        private fun normalize(text: String) = Normalizer.normalize(text.trim(), Normalizer.Form.NFC)

        private fun truncate(text: String) =
            if (lengthOf(text) <= MAX_LENGTH) {
                text
            } else {
                text.substring(0, text.offsetByCodePoints(0, MAX_LENGTH)).trim()
            }
    }
}
