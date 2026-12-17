package com.vidi.support

import org.springframework.boot.test.context.TestConfiguration
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Primary
import java.time.Instant

/** 테스트에서 [MutableClock]을 기본 Clock으로 쓰게 한다. */
@TestConfiguration(proxyBeanMethods = false)
class TestClockConfig {
    @Bean
    @Primary
    fun mutableClock(): MutableClock = MutableClock(Instant.parse("2026-01-01T00:00:00Z"))
}
