package com.vidi.domain.auth.controller

import com.vidi.domain.auth.controller.docs.SignupControllerDocs
import com.vidi.domain.auth.dto.CodeSentResponse
import com.vidi.domain.auth.dto.EmailRequest
import com.vidi.domain.auth.dto.ReapplyRequest
import com.vidi.domain.auth.dto.SignupRequest
import com.vidi.domain.auth.dto.VerifyEmailRequest
import com.vidi.domain.auth.service.SignupEmailService
import com.vidi.domain.auth.service.SignupService
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.web.bind.annotation.ModelAttribute
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.security.Principal

@Tag(name = "회원가입")
@RestController
class SignupController(
    private val emails: SignupEmailService,
    private val service: SignupService,
) : SignupControllerDocs {
    @PostMapping("/api/auth/email-verifications")
    @ResponseStatus(HttpStatus.ACCEPTED)
    override fun send(
        @Valid @RequestBody input: EmailRequest,
    ): CodeSentResponse {
        emails.send(input.email.lowercase())
        return CodeSentResponse()
    }

    @PostMapping("/api/auth/email-verifications/verify")
    override fun verify(
        @Valid @RequestBody input: VerifyEmailRequest,
    ) = emails.verify(input.email.lowercase(), input.code)

    @PostMapping("/api/auth/signup", consumes = [MediaType.MULTIPART_FORM_DATA_VALUE])
    @ResponseStatus(HttpStatus.CREATED)
    override fun signup(
        @Valid @ModelAttribute input: SignupRequest,
    ) = service.signup(input)

    @PostMapping("/api/me/applications", consumes = [MediaType.MULTIPART_FORM_DATA_VALUE])
    @ResponseStatus(HttpStatus.CREATED)
    override fun reapply(
        principal: Principal,
        @Valid @ModelAttribute input: ReapplyRequest,
    ) = service.reapply(principal.name.toLong(), input)
}
