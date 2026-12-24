package com.overwrit.member.domain.repository

import com.overwrit.global.MemberId
import com.overwrit.member.domain.entity.Member
import com.overwrit.member.domain.vo.LoginIdentity

interface MemberRepository {
    fun find(id: MemberId): Member?

    fun findByIdentity(identity: LoginIdentity): Member?

    /** 회원과 첫 로그인 수단을 저장한다. 그 사이 같은 수단으로 가입한 회원이 있으면 저장하지 않고 그 회원을 돌려준다. */
    fun join(
        member: Member,
        identity: LoginIdentity,
    ): Member

    fun save(member: Member): Member
}
