package com.overwrit.member.infrastructure.security

import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.security.core.context.SecurityContext
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.web.context.HttpRequestResponseHolder
import org.springframework.security.web.context.SecurityContextRepository
import org.springframework.session.FindByIndexNameSessionRepository.PRINCIPAL_NAME_INDEX_NAME
import org.springframework.stereotype.Component
import java.time.Duration
import java.util.UUID

/**
 * 세션에 회원 ID 문자열 하나만 남긴다.
 *
 * Spring의 기본 구현은 로그인 서비스가 준 프로필까지 통째로 저장한다. 문자열만 두면 Spring 버전을 올려도 세션을 읽을 수 있다.
 */
@Component
class MemberSessionRepository : SecurityContextRepository {
    /** 회원이 아닌 인증 정보(로그인 도중 서비스가 준 프로필)는 저장하지 않는다. */
    override fun saveContext(
        context: SecurityContext,
        request: HttpServletRequest,
        response: HttpServletResponse,
    ) {
        val member = context.authentication as? MemberAuthentication ?: return
        request.session.apply {
            setAttribute(PRINCIPAL_NAME_INDEX_NAME, member.memberId.toString())
            maxInactiveInterval = LOGIN_LIFETIME.toSeconds().toInt()
        }
    }

    @Deprecated("SecurityContextRepository가 아직 요구한다")
    override fun loadContext(holder: HttpRequestResponseHolder): SecurityContext =
        SecurityContextHolder.createEmptyContext().apply {
            authentication = memberIdOf(holder.request)?.let { MemberAuthentication(UUID.fromString(it)) }
        }

    override fun containsContext(request: HttpServletRequest) = memberIdOf(request) != null

    private fun memberIdOf(request: HttpServletRequest) =
        request.getSession(false)?.getAttribute(PRINCIPAL_NAME_INDEX_NAME) as String?

    private companion object {
        val LOGIN_LIFETIME: Duration = Duration.ofDays(30)
    }
}
