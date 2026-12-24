package com.overwrit.member.application.usecase

import com.overwrit.global.MemberId
import com.overwrit.member.application.dto.MyInfoResponse
import com.overwrit.member.application.dto.toMyInfoResponse
import com.overwrit.member.domain.entity.MemberNotFoundException
import com.overwrit.member.domain.repository.MemberRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@Service
class ReadMyInfoUseCase(
    private val members: MemberRepository,
) {
    @Transactional(readOnly = true)
    fun execute(memberId: UUID): MyInfoResponse =
        members.find(MemberId(memberId))?.toMyInfoResponse() ?: throw MemberNotFoundException()
}
