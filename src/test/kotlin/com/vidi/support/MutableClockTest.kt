package com.vidi.support

import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Test
import org.springframework.context.support.GenericApplicationContext
import org.springframework.test.context.TestContext
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset

class MutableClockTest {
    @Test
    fun `withZone은 시각을 공유하고 시간대만 바꾼다`() {
        val clock = MutableClock(Instant.parse("2026-03-01T00:00:00Z"))
        val seoul = clock.withZone(ZoneId.of("Asia/Seoul"))

        clock.now = Instant.parse("2026-03-01T15:00:00Z")

        seoul.zone shouldBe ZoneId.of("Asia/Seoul")
        LocalDateTime.now(seoul) shouldBe LocalDateTime.parse("2026-03-02T00:00:00")
        clock.withZone(ZoneOffset.UTC) shouldBeSameInstanceAs clock
    }

    @Test
    fun `리스너는 테스트 메서드마다 시각을 초기값으로 되돌린다`() {
        val clock = MutableClock(Instant.parse("2030-01-01T00:00:00Z"))
        val context =
            GenericApplicationContext().apply {
                beanFactory.registerSingleton("mutableClock", clock)
                refresh()
            }
        val testContext = mockk<TestContext> { every { applicationContext } returns context }

        MutableClockResetListener().beforeTestMethod(testContext)

        clock.now shouldBe MutableClock.INITIAL
    }
}
