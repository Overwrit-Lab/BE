package com.overwrit.global

import java.util.UUID

/** 요청을 보낸 회원 */
interface CurrentMember {
    val id: UUID
}
