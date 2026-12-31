package com.vidi.domain.review.controller.docs

import com.vidi.global.config.ApiErrors
import com.vidi.global.config.ErrorResponseDocs
import com.vidi.global.error.ErrorCode
import com.vidi.global.response.ErrorResponse.FieldError
import io.swagger.v3.oas.models.PathItem.HttpMethod
import org.springframework.context.annotation.Profile
import org.springframework.stereotype.Component

@Component
@Profile("local & !prod")
class ReviewErrorDocs :
    ErrorResponseDocs(
        ApiErrors(
            HttpMethod.POST,
            "/api/admin/candidates/{candidateId}/review",
            listOf(
                ErrorCode.INVALID_INPUT,
                ErrorCode.UNAUTHORIZED,
                ErrorCode.FORBIDDEN,
                ErrorCode.NOT_FOUND,
                ErrorCode.CANDIDATE_ALREADY_REVIEWED,
            ),
            FieldError("comment", "검토 의견을 입력해 주세요."),
        ),
        ApiErrors(
            HttpMethod.GET,
            "/api/admin/reviews",
            listOf(ErrorCode.INVALID_INPUT, ErrorCode.UNAUTHORIZED, ErrorCode.FORBIDDEN),
            FieldError("to", "검토일 끝은 시작보다 빠를 수 없습니다."),
        ),
    )
