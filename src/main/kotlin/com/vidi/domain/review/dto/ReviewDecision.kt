package com.vidi.domain.review.dto

import com.fasterxml.jackson.annotation.JsonCreator
import com.vidi.domain.review.entity.CandidateReviewStatus

enum class ReviewDecision(
    val entityStatus: CandidateReviewStatus,
) {
    FORWARD(CandidateReviewStatus.FORWARD),
    EXCLUDE(CandidateReviewStatus.EXCLUDE),
    ;

    companion object {
        fun from(status: CandidateReviewStatus): ReviewDecision? = entries.find { it.entityStatus == status }

        // 되돌릴 수 없는 처리라 1을 EXCLUDE로 읽는 Jackson의 순번 변환을 막고 이름만 받는다.
        @JvmStatic
        @JsonCreator
        fun parse(name: String): ReviewDecision = valueOf(name)
    }
}
