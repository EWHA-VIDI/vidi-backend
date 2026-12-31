package com.vidi.domain.analysis.dto

import com.vidi.domain.review.dto.ReviewResultResponse
import com.vidi.domain.review.dto.ReviewStatus
import io.swagger.v3.oas.annotations.media.Schema
import java.time.Instant

@Schema(
    requiredProperties = [
        "candidateId", "productId", "productName", "score", "detectedAt",
        "reviewStatus", "readOnly", "sameProductClusters", "signals", "graph",
    ],
)
data class CandidateDetailResponse(
    @field:Schema(description = "후보 ID이자 군집 번호", example = "15")
    val candidateId: Long,
    @field:Schema(description = "대표 제품 ID", example = "3")
    val productId: Long,
    @field:Schema(example = "루미에 앰플 세럼")
    val productName: String,
    @field:Schema(description = "탐지 점수(0~100)", example = "78")
    val score: Int,
    @field:Schema(description = "분석이 끝난 시각(UTC)", example = "2026-11-06T03:05:41Z")
    val detectedAt: Instant,
    @field:Schema(description = "1차 검토 상태. PENDING(검토 대기), FORWARDED(전달), EXCLUDED(제외)")
    val reviewStatus: ReviewStatus,
    @field:Schema(description = "전달하거나 제외한 후보면 true")
    val readOnly: Boolean,
    @field:Schema(description = "같은 제품의 다른 후보. 없으면 빈 배열")
    val sameProductClusters: List<SameProductCandidateResponse>,
    val signals: ClusterSignalsResponse,
    val graph: ClusterGraphResponse,
    @field:Schema(description = "1차 검토 결과. 검토 대기면 null", nullable = true)
    val review: ReviewResultResponse?,
)

@Schema(requiredProperties = ["candidateId"])
data class SameProductCandidateResponse(
    @field:Schema(description = "후보 ID이자 군집 번호", example = "12")
    val candidateId: Long,
)
