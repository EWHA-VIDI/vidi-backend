package com.vidi.domain.member.service

import com.vidi.global.error.BusinessException
import com.vidi.global.error.ErrorCode
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Service

@Service
class ApplicationDocumentQueryService(
    private val jdbc: JdbcClient,
    private val documents: ApplicationDocuments,
) {
    fun read(applicationId: Long): ByteArray {
        val key =
            jdbc
                .sql("SELECT pdf_url FROM member_application WHERE application_id=?")
                .param(applicationId)
                .query(String::class.java)
                .optional()
                .orElseThrow { BusinessException(ErrorCode.NOT_FOUND) }
        return documents.read(key)
    }
}
