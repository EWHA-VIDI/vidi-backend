package com.vidi.domain.auth.dto

import com.vidi.domain.member.entity.MemberRole
import com.vidi.domain.member.entity.MemberStatus
import io.swagger.v3.oas.annotations.media.Schema

@Schema(requiredProperties = ["accessToken", "role", "status"])
data class AuthSessionResponse(
    val accessToken: String,
    val role: MemberRole,
    val status: MemberStatus,
) {
    override fun toString(): String = "AuthSessionResponse(role=$role, status=$status)"
}
