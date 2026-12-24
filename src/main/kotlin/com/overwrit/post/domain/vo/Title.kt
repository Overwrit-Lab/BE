package com.overwrit.post.domain.vo

import com.overwrit.global.isStorable
import com.overwrit.global.lengthOf

/** 초안은 제목이 비어 있어도 된다. */
@JvmInline
value class Title(
    val value: String,
) {
    init {
        if (!isStorable(value)) throw InvalidPostException("title", "저장할 수 없는 문자가 있습니다")
        if (lengthOf(value) > MAX_LENGTH) throw InvalidPostException("title", "${MAX_LENGTH}자를 넘을 수 없습니다")
    }

    private companion object {
        const val MAX_LENGTH = 200
    }
}
