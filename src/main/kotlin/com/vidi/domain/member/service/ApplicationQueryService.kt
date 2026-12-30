package com.vidi.domain.member.service

import com.vidi.domain.member.dto.ApplicationReview
import com.vidi.domain.member.dto.ApplicationState
import com.vidi.global.error.BusinessException
import com.vidi.global.error.ErrorCode
import com.vidi.global.response.PageResponse
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.sql.ResultSet

@Service
@Transactional(readOnly = true)
class ApplicationQueryService(
    private val jdbc: JdbcClient,
) {
    fun detail(id: Long) =
        jdbc
            .sql("SELECT $COLUMNS $SOURCE WHERE a.application_id=?")
            .param(id)
            .query { row, _ -> map(row) }
            .optional()
            .orElseThrow { BusinessException(ErrorCode.NOT_FOUND) }

    fun list(
        status: ApplicationState?,
        page: Int,
        size: Int,
    ): PageResponse<ApplicationReview> {
        if (page < 0 || size !in 1..MAX_PAGE_SIZE) throw BusinessException(ErrorCode.INVALID_INPUT)
        val filter = " WHERE (:status IS NULL OR a.status=:status)"
        val count =
            jdbc
                .sql("SELECT COUNT(*) $SOURCE $filter")
                .param("status", status?.name)
                .query(Long::class.java)
                .single()
        val rows =
            jdbc
                .sql(
                    "SELECT $COLUMNS $SOURCE $filter " +
                        "ORDER BY a.created_at DESC,a.application_id DESC LIMIT :size OFFSET :offset",
                ).param("status", status?.name)
                .param("size", size)
                .param("offset", page.toLong() * size)
                .query { row, _ -> map(row) }
                .list()
        val pages = ((count + size - 1) / size).toInt()
        return PageResponse(rows, page, size, count, pages, page.toLong() + 1 < pages)
    }

    private fun map(row: ResultSet) =
        ApplicationReview(
            row.getLong("application_id"),
            row.getString("name"),
            row.getString("organization"),
            row.getString("email"),
            ApplicationState.valueOf(row.getString("status")),
            row.getTimestamp("created_at").toInstant(),
            row.getTimestamp("processed_at")?.toInstant(),
            row.getString("reject_reason"),
        )

    private companion object {
        const val SOURCE = "FROM member_application a JOIN member m ON m.member_id=a.investigator_id"
        const val COLUMNS =
            "a.application_id, m.name, m.organization, m.email, a.status, " +
                "a.created_at, a.processed_at, a.reject_reason"
        const val MAX_PAGE_SIZE = 100
    }
}
