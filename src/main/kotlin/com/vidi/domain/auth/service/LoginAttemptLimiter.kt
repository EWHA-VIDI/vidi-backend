package com.vidi.domain.auth.service

import com.vidi.global.error.BusinessException
import com.vidi.global.error.ErrorCode
import org.springframework.stereotype.Component
import java.time.Clock
import java.time.Duration
import java.time.Instant

@Component
class LoginAttemptLimiter(
    private val clock: Clock,
) {
    private class Window(
        val expiresAt: Instant,
        var count: Int = 0,
    )

    private val windows = linkedMapOf<String, Window>()

    // 비밀번호 비교 전에 횟수를 예약해 동시 요청도 같은 제한을 적용한다.
    @Synchronized
    fun record(email: String) {
        val now = clock.instant()
        val entries = windows.entries.iterator()
        while (entries.hasNext()) {
            if (entries.next().value.expiresAt > now) break
            entries.remove()
        }
        val key = email.lowercase()
        if (key !in windows && windows.size >= MAX_KEYS) throw BusinessException(ErrorCode.LOGIN_RATE_LIMITED)
        val window = windows.getOrPut(key) { Window(now.plus(WINDOW)) }
        if (window.count >= MAX_ATTEMPTS) throw BusinessException(ErrorCode.LOGIN_RATE_LIMITED)
        window.count++
    }

    @Synchronized
    fun clear(email: String) {
        windows.remove(email.lowercase())
    }

    private companion object {
        const val MAX_KEYS = 10000
        const val MAX_ATTEMPTS = 5
        val WINDOW: Duration = Duration.ofMinutes(5)
    }
}
