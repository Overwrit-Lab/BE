package com.overwrit.member.infrastructure.security

import jakarta.servlet.DispatcherType
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpMethod
import org.springframework.http.HttpStatus
import org.springframework.http.client.SimpleClientHttpRequestFactory
import org.springframework.http.converter.FormHttpMessageConverter
import org.springframework.security.config.ObjectPostProcessor
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.core.Authentication
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient
import org.springframework.security.oauth2.client.endpoint.OAuth2AccessTokenResponseClient
import org.springframework.security.oauth2.client.endpoint.OAuth2AuthorizationCodeGrantRequest
import org.springframework.security.oauth2.client.endpoint.RestClientAuthorizationCodeTokenResponseClient
import org.springframework.security.oauth2.client.http.OAuth2ErrorResponseErrorHandler
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService
import org.springframework.security.oauth2.client.web.DefaultOAuth2AuthorizationRequestResolver
import org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestCustomizers
import org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestRedirectFilter
import org.springframework.security.oauth2.client.web.OAuth2AuthorizedClientRepository
import org.springframework.security.oauth2.core.http.converter.OAuth2AccessTokenResponseHttpMessageConverter
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.authentication.AuthenticationFailureHandler
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler
import org.springframework.security.web.csrf.CookieCsrfTokenRepository
import org.springframework.web.client.RestClient
import org.springframework.web.client.RestTemplate
import org.springframework.web.servlet.HandlerExceptionResolver
import java.time.Duration

/** 로그인과 접근 규칙. 설계는 docs/MEMBER.md 2절에 있다. */
@Configuration
class SecurityConfig(
    @Value("\${overwrit.web-origin}") private val webOrigin: String,
    @Value("\${server.servlet.session.cookie.secure}") private val secureCookie: Boolean,
) {
    @Bean
    fun securityFilterChain(
        http: HttpSecurity,
        clients: ClientRegistrationRepository,
        loginResult: LoginResultHandler,
        sessions: MemberSessionRepository,
        @Qualifier("handlerExceptionResolver") errors: HandlerExceptionResolver,
    ): SecurityFilterChain =
        http
            .authorizeHttpRequests {
                it.dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                it.requestMatchers("/actuator/health", "/v3/api-docs/**", "/v3/api-docs.yaml").permitAll()
                // 공개 경로의 {memberId} 자리에 me가 걸리지 않게 먼저 적는다.
                it.requestMatchers("/api/v1/members/me/**").authenticated()
                it.requestMatchers(HttpMethod.GET, *PUBLIC_PATHS).permitAll()
                it.requestMatchers(HttpMethod.HEAD, *PUBLIC_PATHS).permitAll()
                it.anyRequest().authenticated()
            }.oauth2Login { login ->
                login.loginPage("$webOrigin/login")
                login.authorizationEndpoint { it.authorizationRequestResolver(loginRequests(clients)) }
                login.redirectionEndpoint { it.baseUri("/api/v1/auth/callback/*") }
                login.authorizedClientRepository(ForgetfulClientRepository)
                login.tokenEndpoint { it.accessTokenResponseClient(tokenClient()) }
                login.userInfoEndpoint {
                    it.userService(DefaultOAuth2UserService().apply { setRestOperations(profileClient()) })
                    // Google의 이름은 ID 토큰에 들어 있다. 한 번 더 묻지 않는다.
                    it.oidcUserService(OidcUserService().apply { setRetrieveUserInfo { false } })
                }
                login.successHandler(loginResult)
                login.failureHandler(loginResult)
                login.withObjectPostProcessor(FailLoginRequestsWith(loginResult))
            }.logout {
                it.logoutUrl("/api/v1/auth/logout")
                it.logoutSuccessHandler(HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT))
            }.csrf {
                it.spa()
                it.csrfTokenRepository(csrfTokens())
            }.exceptionHandling { handling ->
                // 응답은 ApiExceptionHandler 한 곳에서 만든다.
                handling.authenticationEntryPoint { request, response, error ->
                    errors.resolveException(request, response, null, error)
                }
                handling.accessDeniedHandler { request, response, error ->
                    errors.resolveException(request, response, null, error)
                }
            }.securityContext { it.securityContextRepository(sessions) }
            // 거부한 요청을 기억하지 않는다. 기억하면 로그인하지 않은 요청마다 세션이 생긴다.
            .requestCache { it.disable() }
            .build()

    private fun loginRequests(clients: ClientRegistrationRepository) =
        DefaultOAuth2AuthorizationRequestResolver(clients, "/api/v1/auth/login").apply {
            setAuthorizationRequestCustomizer(OAuth2AuthorizationRequestCustomizers.withPkce())
        }

    /** FE의 코드가 읽어 헤더로 보내야 하므로 HttpOnly가 아니다. */
    private fun csrfTokens() =
        CookieCsrfTokenRepository.withHttpOnlyFalse().apply {
            setCookieCustomizer { it.secure(secureCookie).sameSite("Lax") }
        }

    /** RestClientAuthorizationCodeTokenResponseClient의 기본 구성에 시간 제한만 더했다. */
    private fun tokenClient(): OAuth2AccessTokenResponseClient<OAuth2AuthorizationCodeGrantRequest> =
        RestClientAuthorizationCodeTokenResponseClient().apply {
            setRestClient(
                RestClient
                    .builder()
                    .requestFactory(timeLimitedRequests())
                    .configureMessageConverters {
                        it.addCustomConverter(FormHttpMessageConverter())
                        it.addCustomConverter(OAuth2AccessTokenResponseHttpMessageConverter())
                    }.defaultStatusHandler({ it.isError }) { request, response ->
                        OAuth2ErrorResponseErrorHandler().handleError(request.uri, request.method, response)
                    }.build(),
            )
        }

    /** DefaultOAuth2UserService가 아직 RestTemplate만 받는다. */
    @Suppress("DEPRECATION")
    private fun profileClient() =
        RestTemplate().apply {
            requestFactory = timeLimitedRequests()
            errorHandler = OAuth2ErrorResponseErrorHandler()
        }

    /** 로그인 서비스가 느려져도 요청 스레드가 묶이지 않게 한다. */
    private fun timeLimitedRequests() =
        SimpleClientHttpRequestFactory().apply {
            setConnectTimeout(Duration.ofSeconds(3))
            setReadTimeout(Duration.ofSeconds(5))
        }

    private companion object {
        val PUBLIC_PATHS =
            arrayOf(
                "/api/v1/members/{memberId}/posts",
                "/api/v1/members/{memberId}/posts/{slug}",
                "/api/v1/members/{memberId}/tags",
            )
    }
}

/** 없는 로그인 서비스를 고른 요청도 500이 아니라 로그인 실패로 다룬다. Spring은 이 처리기를 바꾸는 설정을 따로 두지 않았다. */
private class FailLoginRequestsWith(
    private val handler: AuthenticationFailureHandler,
) : ObjectPostProcessor<OAuth2AuthorizationRequestRedirectFilter> {
    override fun <O : OAuth2AuthorizationRequestRedirectFilter> postProcess(filter: O): O =
        filter.apply { setAuthenticationFailureHandler(handler) }
}

/** 로그인 서비스가 준 토큰은 프로필을 읽고 나면 쓸 일이 없다. 보관하지 않는다. */
private object ForgetfulClientRepository : OAuth2AuthorizedClientRepository {
    override fun <T : OAuth2AuthorizedClient> loadAuthorizedClient(
        clientRegistrationId: String,
        principal: Authentication,
        request: HttpServletRequest,
    ): T? = null

    override fun saveAuthorizedClient(
        authorizedClient: OAuth2AuthorizedClient,
        principal: Authentication,
        request: HttpServletRequest,
        response: HttpServletResponse,
    ) = Unit

    override fun removeAuthorizedClient(
        clientRegistrationId: String,
        principal: Authentication,
        request: HttpServletRequest,
        response: HttpServletResponse,
    ) = Unit
}
