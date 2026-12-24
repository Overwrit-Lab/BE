package com.overwrit.member.infrastructure.security

import com.overwrit.global.CurrentMember
import org.springframework.security.authentication.AbstractAuthenticationToken
import org.springframework.security.core.authority.AuthorityUtils
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.stereotype.Component
import java.util.UUID

/** 로그인한 회원. 회원 ID 말고는 아무것도 담지 않는다. */
class MemberAuthentication(
    val memberId: UUID,
) : AbstractAuthenticationToken(AuthorityUtils.NO_AUTHORITIES) {
    init {
        isAuthenticated = true
    }

    override fun getPrincipal(): Any = memberId

    override fun getCredentials(): Any? = null
}

@Component
class LoggedInMember : CurrentMember {
    override val id: UUID
        get() = (SecurityContextHolder.getContext().authentication as MemberAuthentication).memberId
}
