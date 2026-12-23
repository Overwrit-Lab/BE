package com.overwrit.post.domain.vo

import java.util.UUID
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlin.uuid.toJavaUuid

@JvmInline
value class PostId(
    val value: UUID,
) {
    companion object {
        /** 만든 순서로 정렬되는 UUIDv7 */
        @OptIn(ExperimentalUuidApi::class)
        fun generate() = PostId(Uuid.generateV7().toJavaUuid())
    }
}
