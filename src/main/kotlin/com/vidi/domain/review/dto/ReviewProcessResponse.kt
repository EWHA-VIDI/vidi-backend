package com.vidi.domain.review.dto

import io.swagger.v3.oas.annotations.media.Schema
import java.time.Instant

@Schema(
    requiredProperties = [
        "reviewId", "candidateId", "reviewStatus", "decision", "comment", "reviewerName", "reviewedAt",
    ],
)
data class ReviewProcessResponse(
    @field:Schema(description = "검토 이력 ID", example = "31")
    val reviewId: Long,
    @field:Schema(description = "후보 ID이자 군집 번호", example = "15")
    val candidateId: Long,
    @field:Schema(description = "처리 후 검토 상태", example = "FORWARDED")
    val reviewStatus: ReviewStatus,
    @field:Schema(description = "1차 검토 결과. FORWARD(전달), EXCLUDE(제외)")
    val decision: ReviewDecision,
    @field:Schema(description = "검토 의견", example = "계정 반복 패턴이 뚜렷함. 시간 신호 확인 요망")
    val comment: String,
    @field:Schema(description = "처리한 관리자 이름", example = "서지안")
    val reviewerName: String,
    @field:Schema(description = "검토 일시(UTC)")
    val reviewedAt: Instant,
)
