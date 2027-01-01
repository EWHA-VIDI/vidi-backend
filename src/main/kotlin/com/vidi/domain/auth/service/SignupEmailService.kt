package com.vidi.domain.auth.service

import com.vidi.domain.auth.dto.VerificationResponse
import com.vidi.global.error.BusinessException
import com.vidi.global.error.ErrorCode
import org.springframework.beans.factory.ObjectProvider
import org.springframework.beans.factory.annotation.Value
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.mail.MailException
import org.springframework.mail.SimpleMailMessage
import org.springframework.mail.javamail.JavaMailSender
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.security.MessageDigest
import java.security.SecureRandom
import java.sql.Timestamp
import java.time.Clock
import java.util.HexFormat
import java.util.UUID

@Service
class SignupEmailService(
    private val jdbc: JdbcClient,
    private val encoder: PasswordEncoder,
    private val clock: Clock,
    private val mail: ObjectProvider<JavaMailSender>,
    @Value("\${vidi.signup.from:}") private val from: String,
) {
    private val random = SecureRandom()

    @Transactional
    fun send(email: String) {
        val now = clock.instant()
        checkEmailAvailable(email)
        jdbc
            .sql(
                """INSERT INTO signup_email_verification(email,code_hash,sent_at,expires_at) VALUES(?,'',?,?)
            ON DUPLICATE KEY UPDATE email=email""",
            ).param(email)
            .param(Timestamp.from(now.minusSeconds(COOLDOWN + 1)))
            .param(Timestamp.from(now))
            .update()
        val last =
            jdbc
                .sql("SELECT sent_at FROM signup_email_verification WHERE email=? FOR UPDATE")
                .param(email)
                .query { row, _ -> row.getTimestamp("sent_at").toInstant() }
                .single()
        if (last.plusSeconds(COOLDOWN).isAfter(now)) throw BusinessException(ErrorCode.EMAIL_RATE_LIMITED)
        val code = random.nextInt(CODE_SPACE).toString().padStart(CODE_LENGTH, '0')
        jdbc
            .sql(
                """UPDATE signup_email_verification SET code_hash=?,sent_at=?,expires_at=?,attempts=0,token_hash=NULL
            WHERE email=?""",
            ).param(requireNotNull(encoder.encode(code)))
            .param(Timestamp.from(now))
            .param(Timestamp.from(now.plusSeconds(CODE_TTL)))
            .param(email)
            .update()
        sendMessage(email, code)
    }

    private fun sendMessage(
        email: String,
        code: String,
    ) {
        val sender = mail.ifAvailable ?: throw BusinessException(ErrorCode.MAIL_UNAVAILABLE)
        try {
            sender.send(
                SimpleMailMessage().apply {
                    setTo(email)
                    if (this@SignupEmailService.from.isNotBlank()) setFrom(this@SignupEmailService.from)
                    subject = "VIDI 가입 이메일 인증"
                    text = "인증 코드는 ${code}입니다. 5분 안에 입력해 주세요."
                },
            )
        } catch (ex: MailException) {
            throw BusinessException(ErrorCode.MAIL_UNAVAILABLE, cause = ex)
        }
    }

    private fun checkEmailAvailable(email: String) {
        if (jdbc
                .sql("SELECT COUNT(*) FROM member WHERE email=?")
                .param(email)
                .query(Long::class.java)
                .single() > 0
        ) {
            throw BusinessException(ErrorCode.EMAIL_ALREADY_USED)
        }
    }

    @Transactional(noRollbackFor = [BusinessException::class])
    fun verify(
        email: String,
        code: String,
    ): VerificationResponse {
        val now = clock.instant()
        val hash =
            jdbc
                .sql(
                    """SELECT code_hash FROM signup_email_verification WHERE email=? AND expires_at>?
            AND attempts<? AND token_hash IS NULL FOR UPDATE""",
                ).param(email)
                .param(Timestamp.from(now))
                .param(MAX_ATTEMPTS)
                .query(String::class.java)
                .optional()
                .orElseThrow { BusinessException(ErrorCode.INVALID_VERIFICATION) }
        if (!encoder.matches(code, hash)) {
            jdbc.sql("UPDATE signup_email_verification SET attempts=attempts+1 WHERE email=?").param(email).update()
            throw BusinessException(ErrorCode.INVALID_VERIFICATION)
        }
        val token = UUID.randomUUID().toString()
        val expiry = now.plusSeconds(TICKET_TTL)
        jdbc
            .sql("UPDATE signup_email_verification SET token_hash=?,expires_at=? WHERE email=?")
            .param(digest(token))
            .param(Timestamp.from(expiry))
            .param(email)
            .update()
        return VerificationResponse(token, expiry)
    }

    fun consume(
        email: String,
        token: String,
    ) {
        val consumed =
            jdbc
                .sql("DELETE FROM signup_email_verification WHERE email=? AND token_hash=? AND expires_at>?")
                .param(email)
                .param(digest(token))
                .param(Timestamp.from(clock.instant()))
                .update()
        if (consumed != 1) throw BusinessException(ErrorCode.INVALID_VERIFICATION)
    }

    private fun digest(value: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(value.toByteArray())
        return HexFormat.of().formatHex(digest)
    }

    private companion object {
        const val CODE_LENGTH = 6
        const val CODE_SPACE = 1_000_000
        const val CODE_TTL = 300L
        const val TICKET_TTL = 600L
        const val MAX_ATTEMPTS = 5
        const val COOLDOWN = 60L
    }
}
