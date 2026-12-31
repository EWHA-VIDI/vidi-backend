package com.vidi.domain.investigation.dto

import com.vidi.domain.investigation.entity.CandidateFeedback
import io.swagger.v3.oas.annotations.media.Schema
import java.time.Instant

@Schema(requiredProperties = ["feedbackId", "candidateId", "content", "createdAt"])
data class FeedbackCreateResponse(
    @field:Schema(description = "피드백 ID", example = "7")
    val feedbackId: Long,
    @field:Schema(description = "후보 ID이자 군집 번호", example = "12")
    val candidateId: Long,
    @field:Schema(description = "보낸 의견", example = "같은 계정으로 묶인 근거를 찾기 어렵습니다.")
    val content: String,
    @field:Schema(description = "등록 일시(UTC)")
    val createdAt: Instant,
) {
    companion object {
        fun from(feedback: CandidateFeedback) =
            FeedbackCreateResponse(feedback.id, feedback.clusterId, feedback.content, feedback.createdAt)
    }
}
