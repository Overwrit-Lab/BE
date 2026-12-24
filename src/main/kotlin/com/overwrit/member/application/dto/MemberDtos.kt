package com.overwrit.member.application.dto

import com.overwrit.member.domain.entity.Member
import com.overwrit.member.domain.vo.LoginProvider

data class LogInRequest(
    val provider: LoginProvider,
    /** 서비스가 주는 바뀌지 않는 ID */
    val providerUserId: String,
    /** 첫 로그인 때 이름으로 쓸 값. 앞의 값이 없거나 쓸 수 없으면 다음 값을 쓴다. */
    val nameCandidates: List<String?>,
)

data class UpdateMyInfoRequest(
    val name: String,
)

data class MyInfoResponse(
    val name: String,
)

fun Member.toMyInfoResponse() = MyInfoResponse(name.value)
