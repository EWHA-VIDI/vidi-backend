package com.vidi.domain.member.dto

import java.time.Instant

data class AccountStatusResponse(
    val status: String,
    val organization: String?,
    val appliedAt: Instant?,
    val rejectedAt: Instant?,
    val rejectReason: String?,
    val approvedAt: Instant?,
    val suspendedAt: Instant?,
    val contact: String?,
)
