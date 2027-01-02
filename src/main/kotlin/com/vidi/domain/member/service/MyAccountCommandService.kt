package com.vidi.domain.member.service

import com.vidi.domain.auth.service.LoginAttemptLimiter
import com.vidi.domain.member.dto.ChangePasswordRequest
import com.vidi.domain.member.entity.MemberStatus
import com.vidi.domain.member.repository.MemberRepository
import com.vidi.global.error.BusinessException
import com.vidi.global.error.ErrorCode
import com.vidi.global.response.ErrorResponse.FieldError
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
@Transactional
class MyAccountCommandService(
    private val members: MemberRepository,
    private val encoder: PasswordEncoder,
    private val attempts: LoginAttemptLimiter,
) {
    fun changePassword(
        id: Long,
        input: ChangePasswordRequest,
    ) {
        val member =
            members.findForUpdate(id)?.takeIf { it.status == MemberStatus.ACTIVE }
                ?: throw BusinessException(ErrorCode.FORBIDDEN)
        attempts.record(member.email, id)
        if (!encoder.matches(input.currentPassword, "{bcrypt}" + member.password.removePrefix("{bcrypt}"))) {
            throw BusinessException(ErrorCode.INVALID_INPUT, listOf(FieldError("currentPassword", "현재 비밀번호를 확인해 주세요.")))
        }
        member.changePassword(requireNotNull(encoder.encode(input.newPassword)))
    }
}
