package com.overwrit.member.domain.vo

enum class LoginProvider { GITHUB, GOOGLE }

/** 로그인 수단. [userId] 는 서비스가 주는 바뀌지 않는 ID다. 아이디나 이메일을 넣지 않는다. */
data class LoginIdentity(
    val provider: LoginProvider,
    val userId: String,
)
