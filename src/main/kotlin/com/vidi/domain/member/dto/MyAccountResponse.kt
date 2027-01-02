package com.vidi.domain.member.dto

import java.time.Instant

data class MyAccountResponse(
    val memberId: Long,
    val name: String,
    val email: String,
    val loginId: String,
    val organization: String?,
    val approvedAt: Instant?,
)
