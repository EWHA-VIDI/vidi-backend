package com.vidi.domain.auth.service

import com.vidi.domain.auth.dto.LoginRequest
import com.vidi.domain.member.service.MemberAccess
import com.vidi.domain.member.service.MemberCommandService
import com.vidi.domain.member.service.MemberQueryService
import com.vidi.global.error.BusinessException
import com.vidi.global.error.ErrorCode
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@Service
class AuthCommandService(
    private val members: MemberQueryService,
    private val logins: MemberCommandService,
    private val attempts: LoginAttemptLimiter,
    private val encoder: PasswordEncoder,
) {
    private val dummyHash = encoder.encode(UUID.randomUUID().toString())

    @Transactional
    fun login(input: LoginRequest): MemberAccess {
        val credentials = members.credentials(input.email)
        attempts.record(input.email, credentials?.first)
        val hash = credentials?.second?.removePrefix("{bcrypt}")?.let { "{bcrypt}$it" } ?: dummyHash
        if (!encoder.matches(input.password, hash) || credentials == null) {
            throw BusinessException(ErrorCode.UNAUTHORIZED)
        }
        val member = members.access(credentials.first) ?: throw BusinessException(ErrorCode.UNAUTHORIZED)
        logins.recordLogin(member.id)
        attempts.clear(member.id)
        return member
    }
}
