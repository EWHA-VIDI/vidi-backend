package com.vidi.global.response

import com.fasterxml.jackson.annotation.JsonPropertyOrder
import com.vidi.global.error.ErrorCode

@JsonPropertyOrder("code", "message", "errors", "traceId")
data class ErrorResponse(
    val code: String,
    val message: String,
    val errors: List<FieldError> = emptyList(),
    val traceId: String? = null,
) {
    data class FieldError(
        val field: String,
        val reason: String,
    )

    companion object {
        fun of(
            errorCode: ErrorCode,
            errors: List<FieldError> = emptyList(),
            traceId: String? = null,
        ): ErrorResponse = ErrorResponse(errorCode.name, errorCode.message, errors, traceId)
    }
}
