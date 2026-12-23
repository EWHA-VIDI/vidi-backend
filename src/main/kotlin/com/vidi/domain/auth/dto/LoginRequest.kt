package com.vidi.domain.auth.dto

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

class LoginRequest(
    @field:NotBlank @field:Size(max = 50) val loginId: String,
    @field:NotBlank @field:Size(max = 72) val password: String,
)

class AuthSession(
    val accessToken: String,
    val role: String,
)
