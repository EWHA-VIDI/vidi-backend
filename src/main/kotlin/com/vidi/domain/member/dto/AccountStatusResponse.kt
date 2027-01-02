package com.vidi.domain.member.dto

import com.vidi.domain.member.entity.MemberStatus
import java.time.Instant

data class AccountStatusResponse(
    val status: MemberStatus,
    val organization: String?,
    val appliedAt: Instant?,
    val rejectedAt: Instant?,
    val rejectReason: String?,
    val approvedAt: Instant?,
    val contact: String?,
)
