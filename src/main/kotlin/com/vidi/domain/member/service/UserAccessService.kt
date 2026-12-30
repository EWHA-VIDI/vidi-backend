package com.vidi.domain.member.service

import com.vidi.domain.member.dto.AccessStatus
import com.vidi.domain.member.dto.UserSummary
import com.vidi.domain.member.entity.MemberRole
import com.vidi.domain.member.entity.MemberStatus
import com.vidi.global.error.BusinessException
import com.vidi.global.error.ErrorCode
import com.vidi.global.response.PageResponse
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.sql.ResultSet

@Service
class UserAccessService(
    private val jdbc: JdbcClient,
) {
    @Transactional(readOnly = true)
    fun users(
        role: MemberRole?,
        status: AccessStatus?,
        page: Int,
        size: Int,
    ): PageResponse<UserSummary> {
        if (page < 0 || size !in 1..MAX_PAGE_SIZE) throw BusinessException(ErrorCode.INVALID_INPUT)
        val where = """FROM member WHERE status IN ('ACTIVE','SUSPENDED')
            AND (:role IS NULL OR role=:role) AND (:status IS NULL OR status=:status)"""
        val params = mapOf("role" to role?.name, "status" to status?.name)
        val count =
            jdbc
                .sql("SELECT COUNT(*) $where")
                .params(params)
                .query(Long::class.java)
                .single()
        val rows =
            jdbc
                .sql("SELECT * $where ORDER BY last_login_at DESC, member_id DESC LIMIT :size OFFSET :offset")
                .params(params)
                .param("size", size)
                .param("offset", page.toLong() * size)
                .query { rs, _ -> summary(rs) }
                .list()
        val pages = ((count + size - 1) / size).toInt()
        return PageResponse(rows, page, size, count, pages, page.toLong() + 1 < pages)
    }

    @Transactional
    fun change(
        id: Long,
        target: AccessStatus,
    ): UserSummary {
        val current =
            jdbc
                .sql("SELECT * FROM member WHERE member_id=? FOR UPDATE")
                .param(id)
                .query { rs, _ -> summary(rs) }
                .optional()
                .orElseThrow { BusinessException(ErrorCode.NOT_FOUND) }
        if (current.role != MemberRole.INVESTIGATOR) throw BusinessException(ErrorCode.FORBIDDEN)
        if (current.status !in setOf(MemberStatus.ACTIVE, MemberStatus.SUSPENDED)) {
            throw BusinessException(ErrorCode.CONFLICT)
        }
        if (current.status.name != target.name) {
            jdbc
                .sql(
                    """UPDATE member SET status=:target, access_revision=access_revision+1, updated_at=UTC_TIMESTAMP(6),
                suspended_at=CASE WHEN :target='SUSPENDED' THEN UTC_TIMESTAMP(6) ELSE NULL END WHERE member_id=:id""",
                ).param("target", target.name)
                .param("id", id)
                .update()
        }
        return current.copy(status = MemberStatus.valueOf(target.name))
    }

    private fun summary(rs: ResultSet) =
        UserSummary(
            rs.getLong("member_id"),
            rs.getString("name"),
            rs.getString("organization"),
            rs.getString("email"),
            MemberRole.valueOf(rs.getString("role")),
            MemberStatus.valueOf(rs.getString("status")),
            rs.getTimestamp("last_login_at")?.toInstant(),
        )

    private companion object {
        const val MAX_PAGE_SIZE = 100
    }
}
