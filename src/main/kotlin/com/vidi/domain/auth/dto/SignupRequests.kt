package com.vidi.domain.auth.dto

import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size
import org.springframework.web.multipart.MultipartFile
import java.time.Instant

data class EmailRequest(
    @field:NotBlank @field:Email @field:Size(max = 100) val email: String,
)

data class VerifyEmailRequest(
    @field:NotBlank @field:Email @field:Size(max = 100) val email: String,
    @field:Pattern(regexp = "[0-9]{6}") val code: String,
) {
    override fun toString() = "VerifyEmailRequest([redacted])"
}

data class VerificationResponse(
    val verificationToken: String,
    val expiresAt: Instant,
) {
    override fun toString() = "VerificationResponse([redacted])"
}

data class SignupRequest(
    @field:Email @field:NotBlank @field:Size(max = 100) val email: String = "",
    @field:NotBlank @field:Size(max = 20) val name: String = "",
    @field:NotBlank @field:Size(max = 50) val organization: String = "",
    @field:Size(min = 10, max = 72)
    @field:Pattern(
        regexp = """(?=.*[A-Za-z])(?=.*[0-9])(?=.*[\p{P}\p{S}]).+""",
        message = "영문·숫자·특수문자를 포함해 10자 이상 입력해 주세요.",
    )
    val password: String = "",
    @field:NotBlank @field:Size(max = 128) val verificationToken: String = "",
    @field:NotNull(message = "소속 확인 PDF를 첨부해 주세요.") val document: MultipartFile? = null,
) {
    override fun toString() = "SignupRequest([redacted])"
}

data class ReapplyRequest(
    @field:NotBlank @field:Size(max = 50) val organization: String = "",
    @field:NotNull(message = "소속 확인 PDF를 첨부해 주세요.") val document: MultipartFile? = null,
)

data class SignupResponse(
    val applicationId: Long,
    val status: String = "PENDING",
)

data class CodeSentResponse(
    val sent: Boolean = true,
)
