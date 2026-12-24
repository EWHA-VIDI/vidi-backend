package com.vidi.domain.auth.dto

data class AuthSessionResponse(
    val accessToken: String,
    val role: String,
    val status: String,
) {
    override fun toString(): String = "AuthSessionResponse(role=$role, status=$status)"
}
