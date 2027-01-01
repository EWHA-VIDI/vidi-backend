package com.vidi.domain.auth.service

import com.vidi.domain.auth.dto.ReapplyRequest
import com.vidi.domain.auth.dto.SignupRequest
import com.vidi.domain.auth.dto.SignupResponse
import com.vidi.domain.member.service.ApplicationDocuments
import com.vidi.global.error.BusinessException
import com.vidi.global.error.ErrorCode
import org.springframework.dao.DuplicateKeyException
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.transaction.support.TransactionSynchronization
import org.springframework.transaction.support.TransactionSynchronizationManager
import org.springframework.web.multipart.MultipartFile

@Service
class SignupService(
    private val jdbc: JdbcClient,
    private val emailVerification: SignupEmailService,
    private val documents: ApplicationDocuments,
    private val encoder: PasswordEncoder,
) {
    @Transactional
    fun signup(input: SignupRequest): SignupResponse {
        if (input.password.toByteArray().size > MAX_BYTES) throw BusinessException(ErrorCode.INVALID_INPUT)
        val email = input.email.lowercase()
        emailVerification.consume(email, input.verificationToken)
        try {
            jdbc
                .sql(
                    """INSERT INTO member(login_id,email,name,organization,password,role,status)
                VALUES(?,?,?,?,?,'INVESTIGATOR','PENDING')""",
                ).param(email)
                .param(email)
                .param(input.name.trim())
                .param(input.organization.trim())
                .param(requireNotNull(encoder.encode(input.password)))
                .update()
        } catch (e: DuplicateKeyException) {
            throw BusinessException(ErrorCode.EMAIL_ALREADY_USED, cause = e)
        }
        return application(lastId(), requireNotNull(input.document))
    }

    @Transactional
    fun reapply(
        id: Long,
        input: ReapplyRequest,
    ): SignupResponse {
        val changed =
            jdbc
                .sql(
                    """UPDATE member SET status='PENDING',updated_at=UTC_TIMESTAMP(6),organization=?
                        WHERE member_id=? AND status='REJECTED'""",
                ).param(input.organization.trim())
                .param(id)
                .update()
        if (changed != 1) throw BusinessException(ErrorCode.CONFLICT)
        return application(id, requireNotNull(input.document))
    }

    private fun application(
        id: Long,
        file: MultipartFile,
    ): SignupResponse {
        val key = documents.upload(file)
        TransactionSynchronizationManager.registerSynchronization(
            object : TransactionSynchronization {
                override fun afterCompletion(status: Int) {
                    if (status == TransactionSynchronization.STATUS_ROLLED_BACK) documents.remove(key)
                }
            },
        )
        val name =
            file.originalFilename
                .orEmpty()
                .substringAfterLast('/')
                .substringAfterLast('\\')
                .take(MAX_FILENAME_LENGTH)
        jdbc
            .sql("INSERT INTO member_application(investigator_id,pdf_url,document_name,status) VALUES(?,?,?,'PENDING')")
            .param(id)
            .param(key)
            .param(name.ifBlank { "소속확인서류.pdf" })
            .update()
        return SignupResponse(lastId())
    }

    private fun lastId(): Long = jdbc.sql("SELECT LAST_INSERT_ID()").query(Long::class.java).single()

    private companion object {
        const val MAX_FILENAME_LENGTH = 255
        const val MAX_BYTES = 72
    }
}
