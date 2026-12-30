package com.vidi.domain.member.dto

import java.time.Instant

enum class ApplicationState { PENDING, APPROVED, REJECTED }

enum class ReviewDecision { APPROVED, REJECTED }

data class ReviewRequest(
    val decision: ReviewDecision,
    val rejectReason: String? = null,
)

data class ApplicationReview(
    val applicationId: Long,
    val name: String,
    val organization: String?,
    val email: String,
    val status: ApplicationState,
    val appliedAt: Instant,
    val processedAt: Instant?,
    val rejectReason: String?,
) {
    val documentUrl: String get() = "/api/admin/applications/$applicationId/document"
}
