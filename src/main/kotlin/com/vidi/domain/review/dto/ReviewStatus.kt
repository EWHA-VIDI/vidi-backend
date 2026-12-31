package com.vidi.domain.review.dto

import com.vidi.domain.review.entity.CandidateReviewStatus

enum class ReviewStatus(
    val entityStatus: CandidateReviewStatus,
) {
    PENDING(CandidateReviewStatus.PENDING),
    FORWARDED(CandidateReviewStatus.FORWARD),
    EXCLUDED(CandidateReviewStatus.EXCLUDE),
    ;

    companion object {
        fun from(status: CandidateReviewStatus): ReviewStatus = entries.first { it.entityStatus == status }
    }
}
