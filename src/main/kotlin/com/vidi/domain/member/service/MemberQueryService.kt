package com.vidi.domain.member.service

import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

data class MemberAccess(
    val id: Long,
    val role: String,
    val status: String,
)

@Service
@Transactional(readOnly = true)
class MemberQueryService(
    private val jdbc: JdbcClient,
) {
    fun credentials(loginId: String): Pair<Long, String>? =
        jdbc
            .sql("SELECT member_id, password FROM member WHERE login_id = ?")
            .param(loginId)
            .query { row, _ -> row.getLong("member_id") to row.getString("password") }
            .optional()
            .orElse(null)

    fun access(id: Long): MemberAccess? =
        jdbc
            .sql("SELECT role, status FROM member WHERE member_id = ?")
            .param(id)
            .query { row, _ -> MemberAccess(id, row.getString("role"), row.getString("status")) }
            .optional()
            .orElse(null)
}
