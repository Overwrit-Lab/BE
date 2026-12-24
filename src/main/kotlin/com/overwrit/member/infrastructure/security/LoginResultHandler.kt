package com.overwrit.member.infrastructure.security

import com.overwrit.member.application.dto.LogInRequest
import com.overwrit.member.application.usecase.LogInUseCase
import com.overwrit.member.domain.vo.LoginProvider
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.core.NestedExceptionUtils
import org.springframework.security.core.Authentication
import org.springframework.security.core.AuthenticationException
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.core.context.SecurityContextImpl
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken
import org.springframework.security.oauth2.core.OAuth2AuthenticationException
import org.springframework.security.web.authentication.AuthenticationFailureHandler
import org.springframework.security.web.authentication.AuthenticationSuccessHandler
import org.springframework.stereotype.Component

/** 로그인 서비스에서 돌아온 사람을 회원으로 바꾸고 FE로 보낸다. */
@Component
class LoginResultHandler(
    private val logIn: LogInUseCase,
    private val sessions: MemberSessionRepository,
    @Value("\${overwrit.web-origin}") private val webOrigin: String,
) : AuthenticationSuccessHandler,
    AuthenticationFailureHandler {
    private val log = LoggerFactory.getLogger(javaClass)

    override fun onAuthenticationSuccess(
        request: HttpServletRequest,
        response: HttpServletResponse,
        authentication: Authentication,
    ) {
        val memberId =
            try {
                logIn.execute((authentication as OAuth2AuthenticationToken).toRequest())
            } catch (exception: RuntimeException) {
                log.error("로그인한 회원을 저장하지 못했습니다", exception)
                return redirectToFailure(response)
            }
        val context = SecurityContextImpl(MemberAuthentication(memberId))
        SecurityContextHolder.setContext(context)
        sessions.saveContext(context, request, response)
        response.sendRedirect("$webOrigin/login/complete")
    }

    override fun onAuthenticationFailure(
        request: HttpServletRequest,
        response: HttpServletResponse,
        exception: AuthenticationException,
    ) {
        // 메시지에는 서비스의 응답이 섞일 수 있어 코드와 원인의 종류만 남긴다.
        val code = (exception as? OAuth2AuthenticationException)?.error?.errorCode
        log.warn("로그인 실패: {} ({})", code, NestedExceptionUtils.getMostSpecificCause(exception).javaClass.simpleName)
        redirectToFailure(response)
    }

    private fun redirectToFailure(response: HttpServletResponse) =
        response.sendRedirect("$webOrigin/login?error=failed")

    private fun OAuth2AuthenticationToken.toRequest() =
        LogInRequest(
            provider = LoginProvider.valueOf(authorizedClientRegistrationId.uppercase()),
            // GitHub는 id, Google은 sub. application.yaml에서 정한다.
            providerUserId = name,
            nameCandidates = listOf("name", "login").map { principal.getAttribute<Any>(it) as? String },
        )
}
