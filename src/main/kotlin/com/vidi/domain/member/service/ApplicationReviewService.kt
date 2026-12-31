package com.vidi.domain.member.service

import com.vidi.domain.member.dto.ApplicationReview
import com.vidi.domain.member.dto.ReviewDecision
import com.vidi.domain.member.dto.ReviewRequest
import com.vidi.global.error.BusinessException
import com.vidi.global.error.ErrorCode
import com.vidi.global.response.ErrorResponse.FieldError
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class ApplicationReviewService(
    private val jdbc: JdbcClient,
    private val queries: ApplicationQueryService,
) {
    @Transactional
    fun review(
        id: Long,
        admin: Long,
        input: ReviewRequest,
    ): ApplicationReview {
        val reason = validateReason(input)
        val application =
            jdbc
                .sql("SELECT investigator_id,status FROM member_application WHERE application_id=? FOR UPDATE")
                .param(id)
                .query { rs, _ -> rs.getLong("investigator_id") to rs.getString("status") }
                .optional()
                .orElseThrow { BusinessException(ErrorCode.NOT_FOUND) }
        if (application.second != "PENDING") throw BusinessException(ErrorCode.CONFLICT)
        val status = if (input.decision == ReviewDecision.APPROVED) "ACTIVE" else "REJECTED"
        val changed =
            jdbc
                .sql(
                    "UPDATE member SET status=?,updated_at=UTC_TIMESTAMP(6) " +
                        "WHERE member_id=? AND status='PENDING' AND role='INVESTIGATOR'",
                ).param(status)
                .param(application.first)
                .update()
        if (changed != 1) throw BusinessException(ErrorCode.CONFLICT)
        jdbc
            .sql(
                """UPDATE member_application SET status=:decision, reject_reason=:reason, admin_id=:admin,
            processed_at=UTC_TIMESTAMP(6),updated_at=UTC_TIMESTAMP(6) WHERE application_id=:id""",
            ).param("decision", input.decision.name)
            .param("reason", reason)
            .param("admin", admin)
            .param("id", id)
            .update()
        return queries.detail(id)
    }

    private fun validateReason(input: ReviewRequest): String? {
        val reason = input.rejectReason?.trim()
        val valid =
            when (input.decision) {
                ReviewDecision.REJECTED -> !reason.isNullOrEmpty()
                ReviewDecision.APPROVED -> reason == null
            }
        if (!valid) {
            throw BusinessException(ErrorCode.INVALID_INPUT, listOf(FieldError("rejectReason", "반려할 때만 사유를 입력해 주세요.")))
        }
        return reason
    }
}
