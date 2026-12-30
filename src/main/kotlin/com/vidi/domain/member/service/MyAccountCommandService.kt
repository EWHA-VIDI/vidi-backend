package com.vidi.domain.member.service

import com.vidi.domain.member.dto.ChangePasswordRequest
import com.vidi.global.error.BusinessException
import com.vidi.global.error.ErrorCode
import com.vidi.global.response.ErrorResponse.FieldError
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
@Transactional
class MyAccountCommandService(
    private val jdbc: JdbcClient,
    private val encoder: PasswordEncoder,
) {
    fun rename(
        id: Long,
        name: String,
    ) {
        jdbc
            .sql("UPDATE member SET name=? WHERE member_id=? AND status='ACTIVE'")
            .param(name.trim())
            .param(id)
            .update()
    }

    fun changePassword(
        id: Long,
        input: ChangePasswordRequest,
    ) {
        val current =
            jdbc
                .sql("SELECT password FROM member WHERE member_id=? AND status='ACTIVE' FOR UPDATE")
                .param(id)
                .query(String::class.java)
                .optional()
                .orElseThrow { BusinessException(ErrorCode.FORBIDDEN) }
        if (!encoder.matches(input.currentPassword, "{bcrypt}" + current.removePrefix("{bcrypt}"))) {
            throw BusinessException(ErrorCode.INVALID_INPUT, listOf(FieldError("currentPassword", "현재 비밀번호를 확인해 주세요.")))
        }
        if (input.newPassword.toByteArray().size > MAX_BCRYPT_BYTES) {
            val detail = FieldError("newPassword", "비밀번호는 UTF-8 기준 72바이트 이하여야 합니다.")
            throw BusinessException(ErrorCode.INVALID_INPUT, listOf(detail))
        }
        jdbc
            .sql(
                "UPDATE member SET password=? WHERE member_id=?",
            ).param(requireNotNull(encoder.encode(input.newPassword)))
            .param(id)
            .update()
    }

    private companion object {
        const val MAX_BCRYPT_BYTES = 72
    }
}
