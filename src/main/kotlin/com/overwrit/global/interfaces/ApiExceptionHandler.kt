package com.overwrit.global.interfaces

import com.overwrit.global.DomainException
import org.slf4j.LoggerFactory
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.HttpStatusCode
import org.springframework.http.ProblemDetail
import org.springframework.http.ResponseEntity
import org.springframework.security.access.AccessDeniedException
import org.springframework.security.core.AuthenticationException
import org.springframework.security.web.csrf.CsrfException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.context.request.WebRequest
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler

/** 모든 오류를 RFC 9457 형식에 code를 더해 보낸다. */
@RestControllerAdvice
class ApiExceptionHandler : ResponseEntityExceptionHandler() {
    private val log = LoggerFactory.getLogger(javaClass)

    @ExceptionHandler
    fun handleDomain(exception: DomainException): ProblemDetail {
        val status =
            when (exception.kind) {
                DomainException.Kind.INVALID -> HttpStatus.BAD_REQUEST
                DomainException.Kind.NOT_FOUND -> HttpStatus.NOT_FOUND
                DomainException.Kind.CONFLICT -> HttpStatus.CONFLICT
            }
        return problem(status, exception.code, exception.message)
    }

    /** 보안 필터가 거부한 요청도 여기로 온다. */
    @ExceptionHandler
    fun handleUnauthenticated(exception: AuthenticationException): ProblemDetail =
        problem(HttpStatus.UNAUTHORIZED, "LOGIN_REQUIRED", "로그인이 필요합니다")

    @ExceptionHandler
    fun handleDenied(exception: AccessDeniedException): ProblemDetail =
        if (exception is CsrfException) {
            problem(HttpStatus.FORBIDDEN, "CSRF_INVALID", "보안 토큰이 없거나 맞지 않습니다")
        } else {
            problem(HttpStatus.FORBIDDEN, "FORBIDDEN", "권한이 없습니다")
        }

    @ExceptionHandler
    fun handleUnexpected(exception: Exception): ProblemDetail {
        log.error("처리하지 못한 오류", exception)
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "서버에서 오류가 발생했습니다")
    }

    override fun createResponseEntity(
        body: Any?,
        headers: HttpHeaders,
        statusCode: HttpStatusCode,
        request: WebRequest,
    ): ResponseEntity<Any> {
        val code =
            when {
                statusCode.is5xxServerError -> "INTERNAL_ERROR"
                statusCode == HttpStatus.NOT_FOUND -> "NOT_FOUND"
                statusCode == HttpStatus.METHOD_NOT_ALLOWED -> "METHOD_NOT_ALLOWED"
                else -> "INVALID_REQUEST"
            }
        (body as? ProblemDetail)?.setProperty("code", code)
        return super.createResponseEntity(body, headers, statusCode, request)
    }

    private fun problem(
        status: HttpStatus,
        code: String,
        detail: String?,
    ) = ProblemDetail.forStatusAndDetail(status, detail).apply { setProperty("code", code) }
}
