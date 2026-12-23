package com.overwrit.shared

/** 규칙에 어긋난 요청. [code] 는 FE가 분기하는 값이고, 메시지는 응답에 그대로 나간다. */
abstract class DomainException(
    val kind: Kind,
    val code: String,
    message: String,
) : RuntimeException(message) {
    enum class Kind { INVALID, NOT_FOUND, CONFLICT }
}
