package com.overwrit.post.application.dto

import com.overwrit.post.domain.vo.InvalidPostException
import java.time.DateTimeException
import java.time.Instant

/**
 * 목록에서 마지막으로 읽은 글의 자리. 시각이 같은 글은 [key] 로 순서를 정한다.
 * 쪽 번호로 나누면 그 사이 글이 늘거나 줄 때 빠지거나 겹치는 글이 생긴다.
 */
data class PageCursor<K : Any>(
    val at: Instant,
    val key: K,
) {
    override fun toString() = "${at}_$key"

    companion object {
        const val PAGE_SIZE = 20

        private val FIRST = Instant.EPOCH
        private val LAST = Instant.parse("9999-12-31T00:00:00Z")

        /** [text] 가 없으면 어떤 글보다도 앞선 자리를 돌려준다. 이때 [anyKey] 는 순서에 영향을 주지 않는다. */
        fun <K : Any> of(
            text: String?,
            anyKey: K,
            toKey: (String) -> K?,
        ): PageCursor<K> {
            if (text == null) return PageCursor(LAST, anyKey)
            // PostgreSQL이 다루지 못하는 먼 시각도 거부한다.
            val at = parseTime(text.substringBefore('_'))?.takeIf { it in FIRST..LAST }
            val key = toKey(text.substringAfter('_', missingDelimiterValue = ""))
            if (at == null || key == null) throw InvalidPostException("cursor", "앞서 받은 nextCursor가 아닙니다")
            return PageCursor(at, key)
        }

        private fun parseTime(text: String): Instant? =
            try {
                Instant.parse(text)
            } catch (_: DateTimeException) {
                null
            }
    }
}

/** [rows] 는 다음 쪽이 있는지 알 수 있게 한 쪽보다 하나 더 읽은 결과다. */
fun <T> pageOf(
    rows: List<T>,
    cursorOf: (T) -> PageCursor<*>,
): PageResponse<T> {
    val items = rows.take(PageCursor.PAGE_SIZE)
    val hasNext = rows.size > items.size
    return PageResponse(items, if (hasNext) cursorOf(items.last()).toString() else null)
}
