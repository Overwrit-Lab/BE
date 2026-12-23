package com.overwrit.post.domain.vo

/** 검증을 통과한 글 본문. 블록 JSON을 바꾸지 않고 그대로 갖는다. */
class PostContent private constructor(
    val schemaVersion: Int,
    val blocks: List<*>,
) {
    companion object {
        const val SCHEMA_VERSION = 1
        const val MAX_BYTES = 1024 * 1024
        const val MAX_DEPTH = 50

        /** [blocks] 는 JSON을 Map, List, String, Number, Boolean, null 로 읽은 값이다. */
        fun of(
            schemaVersion: Int,
            blocks: List<*>,
        ): PostContent {
            if (schemaVersion != SCHEMA_VERSION) {
                throw InvalidPostContentException("schemaVersion", "지원하지 않는 버전입니다")
            }
            validateBlocks(JsonField(blocks, "blocks"))
            if (jsonSize(blocks) > MAX_BYTES) {
                throw InvalidPostContentException("blocks", "본문이 너무 큽니다")
            }
            return PostContent(schemaVersion, blocks)
        }
    }
}

/** 본문 내용은 메시지에 넣지 않는다. 로그에 초안이 남지 않게 한다. */
class InvalidPostContentException(
    path: String,
    reason: String,
) : RuntimeException("$path: $reason")
