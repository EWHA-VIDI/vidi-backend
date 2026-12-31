package com.vidi.domain.investigation.dto

import io.swagger.v3.oas.annotations.media.Schema
import java.time.Instant

@Schema(
    requiredProperties = ["feedbackId", "candidateId", "productName", "content", "investigatorName", "createdAt"],
)
data class FeedbackResponse(
    @field:Schema(description = "피드백 ID", example = "7")
    val feedbackId: Long,
    @field:Schema(description = "후보 ID이자 군집 번호. 탐지 후보 상세를 열 때 쓴다", example = "12")
    val candidateId: Long,
    @field:Schema(description = "대표 제품명", example = "루미에 앰플 세럼")
    val productName: String,
    @field:Schema(description = "조사관이 보낸 의견 원문", example = "같은 계정으로 묶인 근거를 찾기 어렵습니다.")
    val content: String,
    @field:Schema(description = "작성한 조사관 이름", example = "한도윤")
    val investigatorName: String,
    @field:Schema(description = "받은 일시(UTC)")
    val createdAt: Instant,
)
