package com.vidi.support

import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

/**
 * 테스트에서 현재 시각을 원하는 값으로 바꿀 수 있는 [Clock].
 *
 * [withZone]은 시각(now)을 공유하면서 시간대만 다른 Clock을 돌려준다. 원본의 now를 바꾸면 그 Clock의 시각도 함께 바뀐다.
 * 테스트마다 [MutableClockResetListener]가 [reset]으로 [INITIAL]로 되돌린다.
 */
class MutableClock(
    var now: Instant = INITIAL,
) : Clock() {
    override fun getZone(): ZoneId = ZoneOffset.UTC

    override fun withZone(zone: ZoneId): Clock = if (zone == ZoneOffset.UTC) this else ZonedView(zone)

    override fun instant(): Instant = now

    fun reset() {
        now = INITIAL
    }

    private inner class ZonedView(
        private val zone: ZoneId,
    ) : Clock() {
        override fun getZone(): ZoneId = zone

        override fun withZone(zone: ZoneId): Clock = this@MutableClock.withZone(zone)

        override fun instant(): Instant = now
    }

    companion object {
        val INITIAL: Instant = Instant.parse("2026-01-01T00:00:00Z")
    }
}
