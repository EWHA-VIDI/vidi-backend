package com.vidi.domain.auth.controller.docs

import com.vidi.domain.auth.dto.CodeSentResponse
import com.vidi.domain.auth.dto.EmailRequest
import com.vidi.domain.auth.dto.ReapplyRequest
import com.vidi.domain.auth.dto.SignupRequest
import com.vidi.domain.auth.dto.SignupResponse
import com.vidi.domain.auth.dto.VerificationResponse
import com.vidi.domain.auth.dto.VerifyEmailRequest
import io.swagger.v3.oas.annotations.Operation
import java.security.Principal

interface SignupControllerDocs {
    @Operation(summary = "가입 이메일 중복 확인과 인증 코드 발송")
    fun send(input: EmailRequest): CodeSentResponse

    @Operation(summary = "6자리 코드 확인 및 가입용 일회용 증표 발급")
    fun verify(input: VerifyEmailRequest): VerificationResponse

    @Operation(summary = "조사관 가입 신청", description = "업무 이메일을 아이디로 사용합니다. 본인 인증과 소속 PDF가 필요합니다.")
    fun signup(input: SignupRequest): SignupResponse

    @Operation(summary = "반려된 신청의 소속·서류 재제출")
    fun reapply(
        principal: Principal,
        input: ReapplyRequest,
    ): SignupResponse
}
