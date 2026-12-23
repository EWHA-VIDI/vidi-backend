package com.vidi.domain.auth.service

import com.vidi.domain.auth.dto.LoginRequest
import com.vidi.domain.member.service.MemberAccess
import com.vidi.domain.member.service.MemberQueryService
import com.vidi.global.error.BusinessException
import com.vidi.global.error.ErrorCode
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import java.util.UUID

@Service
class AuthService(
    private val members: MemberQueryService,
    private val encoder: PasswordEncoder,
) {
    private val dummyHash = encoder.encode(UUID.randomUUID().toString())

    fun login(input: LoginRequest): MemberAccess {
        val credentials = members.credentials(input.loginId)
        val hash = credentials?.second?.removePrefix("{bcrypt}")?.let { "{bcrypt}$it" } ?: dummyHash
        if (!encoder.matches(input.password, hash) || credentials == null) {
            throw BusinessException(ErrorCode.UNAUTHORIZED)
        }
        return members.access(credentials.first) ?: throw BusinessException(ErrorCode.UNAUTHORIZED)
    }
}
