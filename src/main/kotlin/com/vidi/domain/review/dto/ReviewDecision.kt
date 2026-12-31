package com.vidi.domain.review.dto

import com.vidi.domain.review.entity.CandidateReviewStatus

/** 관리자가 고르는 1차 검토 결과. */
enum class ReviewDecision(
    val entityStatus: CandidateReviewStatus,
) {
    FORWARD(CandidateReviewStatus.FORWARD),
    EXCLUDE(CandidateReviewStatus.EXCLUDE),
    ;

    companion object {
        /** 검토 대기면 null이다. */
        fun from(status: CandidateReviewStatus): ReviewDecision? = entries.find { it.entityStatus == status }
    }
}
