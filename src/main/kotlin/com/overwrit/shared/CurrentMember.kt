package com.overwrit.shared

import java.util.UUID

/** 요청을 보낸 회원 */
interface CurrentMember {
    val id: UUID
}
