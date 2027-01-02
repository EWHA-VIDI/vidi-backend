package com.vidi.domain.member.service

import com.vidi.domain.member.repository.MemberRepository
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock

@Service
class MemberCommandService(
    private val members: MemberRepository,
    private val clock: Clock,
) {
    @Transactional
    fun recordLogin(id: Long) {
        members.findByIdOrNull(id)?.recordLogin(clock.instant())
    }
}
