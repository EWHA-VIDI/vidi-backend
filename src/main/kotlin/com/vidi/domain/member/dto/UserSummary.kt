package com.vidi.domain.member.dto

import com.vidi.domain.member.entity.MemberRole
import com.vidi.domain.member.entity.MemberStatus
import java.time.Instant

data class UserSummary(
    val memberId: Long,
    val name: String,
    val organization: String?,
    val email: String,
    val role: MemberRole,
    val status: MemberStatus,
    val lastLoginAt: Instant?,
)

enum class AccessStatus { ACTIVE, SUSPENDED }

data class ChangeAccessRequest(
    val status: AccessStatus,
)
