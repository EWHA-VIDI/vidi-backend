package com.vidi.domain.analysis.dto

import com.vidi.domain.review.dto.ReviewStatus
import io.swagger.v3.oas.annotations.media.Schema
import java.time.LocalDate

@Schema(
    requiredProperties = [
        "candidateId", "productId", "productName", "score",
        "commentCount", "accountCount", "detectedAt", "reviewStatus",
    ],
)
data class CandidateSummaryResponse(
    @field:Schema(description = "후보 ID이자 군집 번호", example = "12")
    val candidateId: Long,
    @field:Schema(description = "대표 제품 ID", example = "3")
    val productId: Long,
    @field:Schema(example = "루미에 앰플 세럼")
    val productName: String,
    @field:Schema(description = "탐지 점수(0~100)", example = "92")
    val score: Int,
    @field:Schema(description = "군집의 댓글 수", example = "37")
    val commentCount: Int,
    @field:Schema(description = "군집의 계정 수", example = "11")
    val accountCount: Int,
    @field:Schema(description = "분석이 끝난 날(한국 시간)", example = "2026-11-04")
    val detectedAt: LocalDate,
    @field:Schema(description = "1차 검토 상태. PENDING(검토 대기), FORWARDED(전달), EXCLUDED(제외)")
    val reviewStatus: ReviewStatus,
)
