package com.overwrit.post.domain.vo

import com.overwrit.global.isStorable
import com.overwrit.global.lengthOf

/** 글 목록과 공유 카드에 보일 요약. 쓰지 않아도 된다. */
@JvmInline
value class Summary(
    val value: String,
) {
    init {
        if (!isStorable(value)) throw InvalidPostException("summary", "저장할 수 없는 문자가 있습니다")
        if (lengthOf(value) > MAX_LENGTH) throw InvalidPostException("summary", "${MAX_LENGTH}자를 넘을 수 없습니다")
    }

    private companion object {
        const val MAX_LENGTH = 300
    }
}
