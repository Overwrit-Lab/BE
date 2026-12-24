package com.overwrit.post.domain.vo

import com.overwrit.global.isStorable
import com.overwrit.global.lengthOf
import java.text.Normalizer

@JvmInline
value class Tags(
    val values: List<String>,
) {
    init {
        if (values.size > MAX_COUNT) throw InvalidPostException("tags", "${MAX_COUNT}개를 넘을 수 없습니다")
        if (values.toSet().size < values.size) throw InvalidPostException("tags", "겹치는 태그가 있습니다")
        if (values.any { it.isBlank() || !isStorable(it) || lengthOf(it) > MAX_LENGTH }) {
            throw InvalidPostException("tags", "태그는 1~${MAX_LENGTH}자여야 합니다")
        }
    }

    companion object {
        private const val MAX_COUNT = 10
        private const val MAX_LENGTH = 30

        /** 같아 보이는 태그가 목록에서 나뉘지 않게 앞뒤 공백을 지우고 NFC로 맞춘다. 대소문자는 필자가 쓴 대로 둔다. */
        fun of(names: List<String>) = Tags(names.map { Normalizer.normalize(it.trim(), Normalizer.Form.NFC) })
    }
}
