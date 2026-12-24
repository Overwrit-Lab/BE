package com.overwrit.global.infrastructure

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.time.Clock
import java.time.ZoneOffset

@Configuration
class GlobalConfig {
    /** DB보다 잘게 나눈 시각이 저장할 때 잘려 응답과 달라지지 않게 밀리초로 맞춘다. */
    @Bean
    fun clock(): Clock = Clock.tickMillis(ZoneOffset.UTC)
}
