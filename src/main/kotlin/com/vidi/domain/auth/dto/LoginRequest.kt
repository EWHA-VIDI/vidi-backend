package com.vidi.domain.auth.dto

import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

data class LoginRequest(
    @field:NotBlank(message = "이메일을 입력해 주세요.")
    @field:Email(message = "올바른 이메일 형식이 아닙니다.")
    @field:Size(max = 100, message = "이메일은 100자 이하로 입력해 주세요.") val email: String,
    @field:Schema(format = "password", accessMode = Schema.AccessMode.WRITE_ONLY)
    @field:NotBlank(message = "비밀번호를 입력해 주세요.")
    @field:Size(max = 72, message = "비밀번호는 72자 이하로 입력해 주세요.") val password: String,
) {
    override fun toString(): String = "LoginRequest([redacted])"
}
