package com.vidi.domain.auth.controller.docs

import com.vidi.global.error.ErrorCode
import com.vidi.global.response.ErrorResponse
import io.swagger.v3.core.converter.ModelConverters
import io.swagger.v3.oas.models.OpenAPI
import io.swagger.v3.oas.models.media.Content
import io.swagger.v3.oas.models.media.MediaType
import io.swagger.v3.oas.models.media.Schema
import io.swagger.v3.oas.models.responses.ApiResponse
import org.springdoc.core.customizers.OpenApiCustomizer
import org.springframework.http.MediaType.APPLICATION_JSON_VALUE

// 공통 오류 DTO가 바뀌면 Swagger의 스키마와 예시도 함께 바뀌도록 실제 모델을 사용한다.
class AuthResponseDocs : OpenApiCustomizer {
    override fun customise(openApi: OpenAPI) {
        val schemas = ModelConverters.getInstance(true).readAll(ErrorResponse::class.java)
        schemas.forEach { (name, schema) -> openApi.components.addSchemas(name, schema) }
        errorsByPath.forEach { (path, errors) ->
            val responses = openApi.paths[path]?.post?.responses ?: return@forEach
            responses["200"]?.content?.let { content ->
                content.remove("*/*")?.let { content.addMediaType(APPLICATION_JSON_VALUE, it) }
            }
            errors.forEach { error ->
                responses.addApiResponse(error.status.value().toString(), errorResponse(error))
            }
        }
    }

    private fun errorResponse(error: ErrorCode): ApiResponse {
        val fields =
            when (error) {
                ErrorCode.INVALID_INPUT -> listOf(ErrorResponse.FieldError("email", "올바른 이메일 형식이 아닙니다."))
                else -> emptyList()
            }
        val json =
            MediaType()
                .schema(Schema<Any>().`$ref`("#/components/schemas/ErrorResponse"))
                .example(ErrorResponse.of(error, fields, "3f9a1c2b7d4e8f60"))
        return ApiResponse().description(error.message).content(Content().addMediaType(APPLICATION_JSON_VALUE, json))
    }

    private val errorsByPath =
        mapOf(
            "/api/auth/login" to
                listOf(
                    ErrorCode.INVALID_INPUT,
                    ErrorCode.UNAUTHORIZED,
                    ErrorCode.UNSUPPORTED_MEDIA_TYPE,
                    ErrorCode.LOGIN_RATE_LIMITED,
                ),
            "/api/auth/refresh" to listOf(ErrorCode.UNAUTHORIZED, ErrorCode.FORBIDDEN),
            "/api/auth/logout" to listOf(ErrorCode.FORBIDDEN),
        )
}
