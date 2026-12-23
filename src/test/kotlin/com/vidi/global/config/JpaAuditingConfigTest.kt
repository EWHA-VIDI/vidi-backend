package com.vidi.global.config

import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Test
import java.time.Clock
import java.time.Instant
import java.util.Optional

class JpaAuditingConfigTest {
    @Test
    fun `Auditing 시각은 주입한 Clock의 현재 시각을 쓴다`() {
        val now = Instant.parse("2026-12-20T00:00:00Z")
        val clock = mockk<Clock> { every { instant() } returns now }

        JpaAuditingConfig().auditingDateTimeProvider(clock).now shouldBe Optional.of(now)
    }
}
