package com.vidi.domain.investigation.dto

import io.swagger.v3.oas.annotations.media.Schema
import java.time.LocalDate

data class InvestigationCandidateSummaryResponse(
    @field:Schema(description = "후보 ID이자 군집 번호", example = "12")
    val candidateId: Long,
    @field:Schema(description = "대표 제품 ID", example = "3")
    val productId: Long,
    val productName: String,
    @field:Schema(description = "탐지 점수(0~100)", example = "92")
    val score: Int,
    @field:Schema(description = "전달일(한국 시간)", example = "2026-11-05")
    val forwardedAt: LocalDate,
    @field:Schema(description = "본인 조사 결과 저장 여부")
    val investigated: Boolean,
)
