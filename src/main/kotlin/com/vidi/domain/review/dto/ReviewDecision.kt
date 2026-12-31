package com.vidi.domain.review.dto

import com.vidi.domain.review.entity.CandidateReviewStatus

enum class ReviewDecision(
    val entityStatus: CandidateReviewStatus,
) {
    FORWARD(CandidateReviewStatus.FORWARD),
    EXCLUDE(CandidateReviewStatus.EXCLUDE),
    ;

    companion object {
        fun from(status: CandidateReviewStatus): ReviewDecision? = entries.find { it.entityStatus == status }
    }
}
