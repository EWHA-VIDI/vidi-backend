package com.vidi.domain.member.dto

import com.vidi.global.validation.BcryptPassword
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size

data class ChangePasswordRequest(
    @field:NotBlank(message = "현재 비밀번호를 입력해 주세요.")
    @field:Size(max = 72, message = "비밀번호는 72자 이하여야 합니다.")
    val currentPassword: String,
    @field:BcryptPassword
    @field:Size(min = 10, max = 72, message = "비밀번호는 10자 이상 72자 이하로 입력해 주세요.")
    @field:Pattern(
        regexp = """(?=.*[A-Za-z])(?=.*[0-9])(?=.*[\p{P}\p{S}]).+""",
        message = "영문, 숫자, 특수문자를 포함해 10자 이상 입력해 주세요.",
    ) val newPassword: String,
) {
    override fun toString(): String = "ChangePasswordRequest([redacted])"
}
