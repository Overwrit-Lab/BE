package com.overwrit.post.domain.vo

import com.overwrit.global.isStorable
import com.overwrit.global.lengthOf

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

    private companion object {
        const val MAX_COUNT = 10
        const val MAX_LENGTH = 30
    }
}
