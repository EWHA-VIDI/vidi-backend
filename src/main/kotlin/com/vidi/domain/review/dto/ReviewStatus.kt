package com.vidi.domain.review.dto

import com.vidi.domain.review.entity.CandidateReviewStatus

/** API에 쓰는 1차 검토 상태. */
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
