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

    // 실제 회원 수로 제한되는 키 공간. 존재하지 않는 이메일로 회원의 제한 창을 밀어낼 수 없다.
    private val members = linkedMapOf<Long, Window>()
    private val unknownEmails = linkedMapOf<String, Window>()
    private var overflow: Window? = null

    // DB가 같은 회원으로 조회하는 이메일은 같은 창을 쓰며, 비밀번호 비교 전에 예약한다.
    @Synchronized
    fun record(
        email: String,
        memberId: Long?,
    ) {
        val now = clock.instant()
        expire(members, now)
        expire(unknownEmails, now)
        val window =
            if (memberId != null) {
                members.getOrPut(memberId) { Window(now.plus(WINDOW)) }
            } else {
                val key = email.lowercase()
                unknownEmails[key] ?: if (unknownEmails.size < MAX_UNKNOWN_KEYS) {
                    Window(now.plus(WINDOW)).also { unknownEmails[key] = it }
                } else {
                    // 가짜 이메일이 저장소를 채워도 정상 회원의 로그인에는 영향을 주지 않는다.
                    overflow?.takeIf { it.expiresAt > now }
                        ?: Window(now.plus(WINDOW)).also { overflow = it }
                }
            }
        if (window.count >= MAX_ATTEMPTS) throw BusinessException(ErrorCode.LOGIN_RATE_LIMITED)
        window.count++
    }

    private fun <K> expire(
        windows: MutableMap<K, Window>,
        now: Instant,
    ) {
        val entries = windows.entries.iterator()
        while (entries.hasNext()) {
            if (entries.next().value.expiresAt > now) break
            entries.remove()
        }
    }

    @Synchronized
    fun clear(memberId: Long) {
        members.remove(memberId)
    }

    private companion object {
        const val MAX_UNKNOWN_KEYS = 10000
        const val MAX_ATTEMPTS = 5
        val WINDOW: Duration = Duration.ofMinutes(5)
    }
}
