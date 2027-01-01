package com.vidi.domain.auth.service

import com.vidi.global.error.BusinessException
import com.vidi.support.MutableClock
import io.kotest.assertions.throwables.shouldThrow
import org.junit.jupiter.api.Test
import java.time.Instant

class LoginAttemptLimiterTest {
    private val clock = MutableClock(Instant.EPOCH)
    private val limiter = LoginAttemptLimiter(clock)

    @Test
    fun `같은 회원의 이메일 표기가 달라도 횟수를 공유하고 만료되면 다시 허용한다`() {
        repeat(5) { limiter.record("demo@example.org", 42L) }
        shouldThrow<BusinessException> { limiter.record("demo@éxample.org", 42L) }
        clock.now = Instant.EPOCH.plusSeconds(300)
        limiter.record("demo@éxample.org", 42L)
    }

    @Test
    fun `가짜 이메일이 저장소를 채워도 정상 회원은 로그인하고 기존 제한은 유지한다`() {
        repeat(5) { limiter.record("limited@example.org", 42L) }
        repeat(10005) { limiter.record("missing$it@example.org", null) }
        shouldThrow<BusinessException> { limiter.record("overflow@example.org", null) }
        limiter.record("real@example.org", 43L)
        shouldThrow<BusinessException> { limiter.record("limited@example.org", 42L) }
        limiter.clear(42L)
        limiter.record("limited@example.org", 42L)
    }
}
