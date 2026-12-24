package com.vidi.domain.auth.dto

import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

data class LoginRequest(
    @field:Schema(
        minLength = 1,
        format = "email",
        example = "investigator@example.org",
        requiredMode = Schema.RequiredMode.REQUIRED,
    )
    @field:NotBlank
    @field:Email
    @field:Size(max = 100) val email: String,
    @field:Schema(
        minLength = 1,
        format = "password",
        accessMode = Schema.AccessMode.WRITE_ONLY,
        requiredMode = Schema.RequiredMode.REQUIRED,
    )
    @field:NotBlank
    @field:Size(max = 72) val password: String,
) {
    override fun toString(): String = "LoginRequest([redacted])"
}
