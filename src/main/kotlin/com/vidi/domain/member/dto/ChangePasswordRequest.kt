package com.vidi.domain.member.dto

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size

data class ChangePasswordRequest(
    @field:NotBlank @field:Size(max = 72) val currentPassword: String,
    @field:Size(min = 10, max = 72)
    @field:Pattern(
        regexp = """(?=.*[A-Za-z])(?=.*[0-9])(?=.*[\p{P}\p{S}]).+""",
        message = "영문, 숫자, 특수문자를 포함해 10자 이상 입력해 주세요.",
    ) val newPassword: String,
) {
    override fun toString(): String = "ChangePasswordRequest([redacted])"
}
