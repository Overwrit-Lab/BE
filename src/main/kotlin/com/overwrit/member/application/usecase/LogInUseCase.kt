package com.overwrit.member.application.usecase

import com.overwrit.member.application.dto.LogInRequest
import com.overwrit.member.domain.entity.Member
import com.overwrit.member.domain.repository.MemberRepository
import com.overwrit.member.domain.vo.LoginIdentity
import com.overwrit.member.domain.vo.MemberName
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.util.UUID

/** 로그인 서비스가 확인해 준 사람의 회원 ID를 돌려준다. 처음이면 가입시킨다. */
@Service
class LogInUseCase(
    private val members: MemberRepository,
    private val clock: Clock,
) {
    @Transactional
    fun execute(request: LogInRequest): UUID {
        val identity = LoginIdentity(request.provider, request.providerUserId)
        val member =
            members.findByIdentity(identity) ?: run {
                val name = MemberName.fromProfile(*request.nameCandidates.toTypedArray())
                members.join(Member.join(name, clock.instant()), identity)
            }
        return member.id.value
    }
}
