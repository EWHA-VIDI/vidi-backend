package com.vidi.domain.auth.dto

import com.vidi.domain.member.entity.MemberRole
import com.vidi.domain.member.entity.MemberStatus
import io.swagger.v3.oas.annotations.media.Schema

@Schema(requiredProperties = ["accessToken", "role", "status"])
data class AuthSessionResponse(
    val accessToken: String,
    @field:Schema(allowableValues = ["ADMIN", "INVESTIGATOR"])
    val role: MemberRole,
    @field:Schema(allowableValues = ["ACTIVE", "PENDING", "REJECTED", "SUSPENDED"])
    val status: MemberStatus,
) {
    override fun toString(): String = "AuthSessionResponse(role=$role, status=$status)"
}
