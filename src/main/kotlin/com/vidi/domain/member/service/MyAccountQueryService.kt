package com.vidi.domain.member.service

import com.vidi.domain.member.dto.AccountStatusResponse
import com.vidi.domain.member.dto.MyAccountResponse
import com.vidi.global.error.BusinessException
import com.vidi.global.error.ErrorCode
import org.springframework.beans.factory.annotation.Value
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
@Transactional(readOnly = true)
class MyAccountQueryService(
    private val jdbc: JdbcClient,
    @Value("\${vidi.account.contact:}") private val contact: String,
) {
    fun profile(id: Long): MyAccountResponse =
        jdbc
            .sql(
                """
                SELECT m.member_id, m.name, m.email, m.login_id, m.organization,
                  (SELECT MAX(processed_at) FROM member_application
                   WHERE investigator_id=m.member_id AND status='APPROVED') AS approved_at
                FROM member m WHERE m.member_id=?
                """.trimIndent(),
            ).param(id)
            .query { row, _ ->
                MyAccountResponse(
                    id,
                    row.getString("name"),
                    row.getString("email"),
                    row.getString("login_id"),
                    row.getString("organization"),
                    row.getTimestamp("approved_at")?.toInstant(),
                )
            }.optional()
            .orElseThrow { BusinessException(ErrorCode.NOT_FOUND) }

    fun status(id: Long): AccountStatusResponse =
        jdbc
            .sql(
                """
                SELECT m.status, m.organization, a.created_at, a.reject_reason, a.processed_at, a.status AS decision,
                       a.document_name
                FROM member m LEFT JOIN member_application a ON a.application_id=(
                  SELECT MAX(application_id) FROM member_application WHERE investigator_id=m.member_id
                ) WHERE m.member_id=?
                """.trimIndent(),
            ).param(id)
            .query { row, _ ->
                val status = row.getString("status")
                val rejected = status == "REJECTED" && row.getString("decision") == "REJECTED"
                val processed = row.getTimestamp("processed_at")?.toInstant()
                AccountStatusResponse(
                    status,
                    row.getString("organization"),
                    row.getTimestamp("created_at")?.toInstant(),
                    processed.takeIf { rejected },
                    row.getString("reject_reason").takeIf { rejected },
                    processed.takeIf { row.getString("decision") == "APPROVED" },
                    contact.takeIf { status == "SUSPENDED" && it.isNotBlank() },
                    row.getString("document_name"),
                )
            }.optional()
            .orElseThrow { BusinessException(ErrorCode.NOT_FOUND) }
}
