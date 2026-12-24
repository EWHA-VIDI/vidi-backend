package com.vidi.domain.auth.dto

import io.swagger.v3.oas.annotations.media.Schema

data class AuthSessionResponse(
    @field:Schema(example = "example-access-token", requiredMode = Schema.RequiredMode.REQUIRED)
    val accessToken: String,
    @field:Schema(
        allowableValues = ["ADMIN", "INVESTIGATOR"],
        example = "INVESTIGATOR",
        requiredMode = Schema.RequiredMode.REQUIRED,
    )
    val role: String,
    @field:Schema(
        allowableValues = ["ACTIVE", "PENDING", "REJECTED", "SUSPENDED"],
        example = "ACTIVE",
        requiredMode = Schema.RequiredMode.REQUIRED,
    )
    val status: String,
) {
    override fun toString(): String = "AuthSessionResponse(role=$role, status=$status)"
}
