package com.vidi.domain.auth.dto

import io.swagger.v3.oas.annotations.media.Schema

@Schema(requiredProperties = ["accessToken", "role", "status"])
data class AuthSessionResponse(
    val accessToken: String,
    @field:Schema(allowableValues = ["ADMIN", "INVESTIGATOR"])
    val role: String,
    @field:Schema(allowableValues = ["ACTIVE", "PENDING", "REJECTED", "SUSPENDED"])
    val status: String,
) {
    override fun toString(): String = "AuthSessionResponse(role=$role, status=$status)"
}
