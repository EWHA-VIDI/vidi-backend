package com.vidi.domain.auth.dto

import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

data class LoginRequest(
    @field:NotBlank @field:Email @field:Size(max = 100) val email: String,
    @field:NotBlank @field:Size(max = 72) val password: String,
) {
    override fun toString(): String = "LoginRequest([redacted])"
}
