package com.vidi.domain.member.repository

import com.vidi.domain.member.entity.MemberApplicationStatus
import java.time.Instant

interface ApplicationStatusProjection {
    val status: MemberApplicationStatus
    val createdAt: Instant
    val processedAt: Instant?
    val rejectReason: String?
}
