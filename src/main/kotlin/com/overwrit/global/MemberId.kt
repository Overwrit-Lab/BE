package com.overwrit.global

import java.util.UUID
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlin.uuid.toJavaUuid

@JvmInline
value class MemberId(
    val value: UUID,
) {
    companion object {
        /** 만든 순서로 정렬되는 UUIDv7 */
        @OptIn(ExperimentalUuidApi::class)
        fun generate() = MemberId(Uuid.generateV7().toJavaUuid())
    }
}
