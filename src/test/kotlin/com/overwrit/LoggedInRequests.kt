package com.overwrit

import com.overwrit.member.infrastructure.security.MemberAuthentication
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcBuilderCustomizer
import org.springframework.context.annotation.Bean
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders
import java.util.UUID

/** MockMvc의 모든 요청을 이 회원이 보낸 것으로 만든다. 로그인 자체는 LoginApiTest가 확인한다. */
@TestConfiguration
class LoggedInRequests {
    @Bean
    fun loggedIn() =
        MockMvcBuilderCustomizer {
            it.defaultRequest(
                MockMvcRequestBuilders.get("/").with(authentication(MemberAuthentication(MEMBER_ID))).with(csrf()),
            )
        }

    companion object {
        val MEMBER_ID: UUID = UUID.randomUUID()
    }
}
