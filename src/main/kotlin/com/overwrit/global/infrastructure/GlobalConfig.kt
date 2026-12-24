package com.overwrit.global.infrastructure

import com.overwrit.global.CurrentMember
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.time.Clock
import java.time.ZoneOffset
import java.util.UUID

@Configuration
class GlobalConfig {
    /** DB보다 잘게 나눈 시각이 저장할 때 잘려 응답과 달라지지 않게 밀리초로 맞춘다. */
    @Bean
    fun clock(): Clock = Clock.tickMillis(ZoneOffset.UTC)

    /** 로그인을 만들기 전까지 모든 요청을 이 회원으로 본다. 설정이 없으면 앱이 뜨지 않는다. */
    @Bean
    fun currentMember(
        @Value("\${overwrit.fixed-member-id}") memberId: UUID,
    ): CurrentMember =
        object : CurrentMember {
            override val id = memberId
        }
}
