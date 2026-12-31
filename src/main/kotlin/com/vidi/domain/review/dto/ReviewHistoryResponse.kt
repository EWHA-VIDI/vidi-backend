package com.vidi.domain.review.dto

import io.swagger.v3.oas.annotations.media.Schema
import java.time.Instant

@Schema(
    requiredProperties = [
        "reviewId", "candidateId", "productName", "decision", "comment", "reviewerName", "reviewedAt",
    ],
)
data class ReviewHistoryResponse(
    @field:Schema(description = "검토 이력 ID", example = "31")
    val reviewId: Long,
    @field:Schema(description = "후보 ID이자 군집 번호. 탐지 후보 상세를 열 때 쓴다", example = "12")
    val candidateId: Long,
    @field:Schema(example = "루미에 앰플 세럼")
    val productName: String,
    @field:Schema(description = "1차 검토 결과. FORWARD(전달), EXCLUDE(제외)")
    val decision: ReviewDecision,
    @field:Schema(description = "검토 의견", example = "계정 반복 패턴이 뚜렷함. 시간 신호 확인 요망")
    val comment: String,
    @field:Schema(description = "처리한 관리자 이름", example = "서지안")
    val reviewerName: String,
    @field:Schema(description = "검토 일시(UTC)")
    val reviewedAt: Instant,
)
