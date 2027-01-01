package com.vidi.domain.auth.service

import com.vidi.domain.auth.dto.SignupRequest
import com.vidi.domain.member.service.ApplicationDocuments
import com.vidi.domain.member.service.MyAccountQueryService
import com.vidi.global.error.BusinessException
import com.vidi.global.error.ErrorCode
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import org.mockito.ArgumentCaptor
import org.mockito.Mockito
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.mail.MailSendException
import org.springframework.mail.SimpleMailMessage
import org.springframework.mail.javamail.JavaMailSender
import org.springframework.mock.web.MockMultipartFile
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.transaction.annotation.Transactional

@SpringBootTest
@Transactional
class SignupFlowTest
    @Autowired
    constructor(
        private val emails: SignupEmailService,
        private val signup: SignupService,
        private val jdbc: JdbcClient,
        private val accounts: MyAccountQueryService,
    ) {
        @MockitoBean lateinit var sender: JavaMailSender

        @MockitoBean lateinit var documents: ApplicationDocuments

        @Test
        fun `메일 발송 실패는 내부 예외 대신 메일 사용 불가 오류로 응답한다`() {
            Mockito
                .doThrow(MailSendException("smtp failure"))
                .`when`(sender)
                .send(Mockito.any(SimpleMailMessage::class.java))
            val error = shouldThrow<BusinessException> { emails.send("mail-fail@example.org") }
            error.errorCode shouldBe ErrorCode.MAIL_UNAVAILABLE
        }

        @Test
        fun `첫 인증 메일과 일회용 인증으로 심사 대기 회원을 만든다`() {
            val email = "signup-test@example.org"
            emails.send(email)
            val message = ArgumentCaptor.forClass(SimpleMailMessage::class.java)
            Mockito.verify(sender).send(message.capture())
            val code = requireNotNull(Regex("[0-9]{6}").find(message.value.text.orEmpty())).value
            val ticket = emails.verify(email, code)
            val pdf = MockMultipartFile("document", "소속.pdf", "application/pdf", byteArrayOf(1))
            Mockito.doReturn("signup-docs/test.pdf").`when`(documents).upload(pdf)
            val request = SignupRequest(email, "테스트", "기관", "SignupPass1!", ticket.verificationToken, pdf)
            val application = signup.signup(request)
            application.status shouldBe "PENDING"
            jdbc
                .sql("SELECT document_name FROM member_application WHERE application_id=?")
                .param(application.applicationId)
                .query(String::class.java)
                .single() shouldBe "소속.pdf"
            val id =
                jdbc
                    .sql("SELECT member_id FROM member WHERE email=?")
                    .param(email)
                    .query(Long::class.java)
                    .single()
            accounts.status(id).documentName shouldBe "소속.pdf"
            shouldThrow<BusinessException> { signup.signup(request) }.errorCode shouldBe ErrorCode.INVALID_VERIFICATION
        }
    }
