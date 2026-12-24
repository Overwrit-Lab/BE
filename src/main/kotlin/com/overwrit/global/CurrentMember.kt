package com.overwrit.global

import java.util.UUID

/** 요청을 보낸 회원. 로그인이 필요한 경로에서만 쓴다. */
interface CurrentMember {
    val id: UUID
}
