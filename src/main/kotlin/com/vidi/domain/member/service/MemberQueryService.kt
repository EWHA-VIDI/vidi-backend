package com.vidi.domain.member.service

import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

data class MemberAccess(
    val id: Long,
    val role: String,
    val status: String,
    val credentialStamp: String,
)

@Service
@Transactional(readOnly = true)
class MemberQueryService(
    private val jdbc: JdbcClient,
) {
    fun credentials(email: String): Pair<Long, String>? =
        jdbc
            .sql("SELECT member_id, password FROM member WHERE email = ? LIMIT 2")
            .param(email)
            .query { row, _ -> row.getLong("member_id") to row.getString("password") }
            .list()
            .singleOrNull()

    fun access(id: Long): MemberAccess? =
        jdbc
            .sql(
                """SELECT role, status, SHA2(CONCAT(password, CHAR(58), access_revision), 256) AS credential_stamp
                    FROM member WHERE member_id = ?""",
            ).param(id)
            .query { row, _ ->
                MemberAccess(id, row.getString("role"), row.getString("status"), row.getString("credential_stamp"))
            }.optional()
            .orElse(null)
}
