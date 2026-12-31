package com.vidi.domain.investigation.controller.docs

import com.vidi.global.config.ApiErrors
import com.vidi.global.config.ErrorResponseDocs
import com.vidi.global.error.ErrorCode
import com.vidi.global.response.ErrorResponse.FieldError
import io.swagger.v3.oas.models.PathItem.HttpMethod
import org.springframework.context.annotation.Profile
import org.springframework.stereotype.Component

@Component
@Profile("local & !prod")
class FeedbackErrorDocs :
    ErrorResponseDocs(
        ApiErrors(
            HttpMethod.POST,
            "/api/investigator/candidates/{candidateId}/feedbacks",
            listOf(ErrorCode.INVALID_INPUT, ErrorCode.UNAUTHORIZED, ErrorCode.FORBIDDEN, ErrorCode.NOT_FOUND),
            FieldError("content", "의견을 입력해 주세요."),
        ),
        ApiErrors(
            HttpMethod.GET,
            "/api/admin/feedbacks",
            listOf(ErrorCode.INVALID_INPUT, ErrorCode.UNAUTHORIZED, ErrorCode.FORBIDDEN),
            FieldError("size", "페이지 크기는 100 이하여야 합니다."),
        ),
    )
