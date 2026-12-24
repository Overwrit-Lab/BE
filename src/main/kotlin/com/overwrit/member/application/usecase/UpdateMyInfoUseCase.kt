package com.overwrit.member.application.usecase

import com.overwrit.global.MemberId
import com.overwrit.member.application.dto.MyInfoResponse
import com.overwrit.member.application.dto.UpdateMyInfoRequest
import com.overwrit.member.application.dto.toMyInfoResponse
import com.overwrit.member.domain.entity.MemberNotFoundException
import com.overwrit.member.domain.repository.MemberRepository
import com.overwrit.member.domain.vo.MemberName
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.util.UUID

@Service
class UpdateMyInfoUseCase(
    private val members: MemberRepository,
    private val clock: Clock,
) {
    @Transactional
    fun execute(
        memberId: UUID,
        request: UpdateMyInfoRequest,
    ): MyInfoResponse {
        val member = members.find(MemberId(memberId)) ?: throw MemberNotFoundException()
        member.rename(MemberName.of(request.name), clock.instant())
        return members.save(member).toMyInfoResponse()
    }
}
