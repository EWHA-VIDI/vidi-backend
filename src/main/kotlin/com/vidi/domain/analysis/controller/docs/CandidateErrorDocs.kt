package com.vidi.domain.analysis.controller.docs

import com.vidi.global.config.ApiErrors
import com.vidi.global.config.ErrorResponseDocs
import com.vidi.global.error.ErrorCode
import com.vidi.global.response.ErrorResponse.FieldError
import io.swagger.v3.oas.models.PathItem.HttpMethod
import org.springframework.context.annotation.Profile
import org.springframework.stereotype.Component

@Component
@Profile("local & !prod")
class CandidateErrorDocs :
    ErrorResponseDocs(
        ApiErrors(
            HttpMethod.GET,
            "/api/admin/candidates",
            listOf(ErrorCode.INVALID_INPUT, ErrorCode.UNAUTHORIZED, ErrorCode.FORBIDDEN),
            FieldError("size", "페이지 크기는 100 이하여야 합니다."),
        ),
        ApiErrors(
            HttpMethod.GET,
            "/api/admin/candidates/{candidateId}",
            listOf(ErrorCode.INVALID_INPUT, ErrorCode.UNAUTHORIZED, ErrorCode.FORBIDDEN, ErrorCode.NOT_FOUND),
            FieldError("candidateId", "형식이 올바르지 않습니다."),
        ),
    )
