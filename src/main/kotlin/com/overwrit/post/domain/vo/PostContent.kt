package com.overwrit.post.domain.vo

/** 검증을 통과한 글 본문. 블록 JSON을 바꾸지 않고 그대로 갖는다. */
class PostContent private constructor(
    val schemaVersion: Int,
    val blocks: List<*>,
) {
    fun requirePublishable() {
        if (blocks.isEmpty()) throw InvalidPostException("blocks", "발행하려면 본문이 있어야 합니다")
        validateBlocks(JsonField(blocks, "blocks", publishing = true))
    }

    companion object {
        const val SCHEMA_VERSION = 1
        const val MAX_BYTES = 1024 * 1024
        const val MAX_DEPTH = 50

        val EMPTY = PostContent(SCHEMA_VERSION, emptyList<Any>())

        /** [blocks] 는 JSON을 Map, List, String, Number, Boolean, null 로 읽은 값이다. */
        fun of(
            schemaVersion: Int,
            blocks: List<*>,
        ): PostContent {
            if (schemaVersion != SCHEMA_VERSION) {
                throw InvalidPostException("schemaVersion", "지원하지 않는 버전입니다")
            }
            validateBlocks(JsonField(blocks, "blocks"))
            if (jsonSize(blocks) > MAX_BYTES) {
                throw InvalidPostException("blocks", "본문이 너무 큽니다")
            }
            return PostContent(schemaVersion, blocks)
        }

        /** 이미 저장된 본문. 규칙이 바뀌어도 예전 글을 열 수 있게 다시 검증하지 않는다. */
        fun restore(
            schemaVersion: Int,
            blocks: List<*>,
        ) = PostContent(schemaVersion, blocks)
    }
}
