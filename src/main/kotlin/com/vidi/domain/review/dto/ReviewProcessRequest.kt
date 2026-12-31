package com.vidi.domain.review.dto

import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Size

private const val MAX_COMMENT_LENGTH = 1000

data class ReviewProcessRequest(
    @field:NotNull(message = "검토 결과를 선택해 주세요.")
    @field:Schema(description = "1차 검토 결과. FORWARD(전달), EXCLUDE(제외)", example = "FORWARD")
    val decision: ReviewDecision?,
    @field:NotBlank(message = "검토 의견을 입력해 주세요.")
    @field:Size(max = MAX_COMMENT_LENGTH, message = "검토 의견은 1000자 이하여야 합니다.")
    @field:Schema(description = "검토 의견 또는 제외 사유", example = "계정 반복 패턴이 뚜렷함. 시간 신호 확인 요망")
    val comment: String?,
)
