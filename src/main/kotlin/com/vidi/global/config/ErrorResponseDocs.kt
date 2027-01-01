package com.vidi.global.config

import com.vidi.global.error.ErrorCode
import com.vidi.global.response.ErrorResponse
import io.swagger.v3.core.converter.ModelConverters
import io.swagger.v3.oas.models.OpenAPI
import io.swagger.v3.oas.models.PathItem
import io.swagger.v3.oas.models.media.Content
import io.swagger.v3.oas.models.media.MediaType
import io.swagger.v3.oas.models.media.Schema
import io.swagger.v3.oas.models.responses.ApiResponse
import org.springdoc.core.customizers.OpenApiCustomizer
import org.springframework.http.MediaType.APPLICATION_JSON_VALUE

/** 문서에 넣을 API 하나의 오류. invalidField는 INVALID_INPUT 예시에 쓴다. */
data class ApiErrors(
    val method: PathItem.HttpMethod,
    val path: String,
    val codes: List<ErrorCode>,
    val invalidField: ErrorResponse.FieldError? = null,
)

/** API별 오류 응답을 실제 ErrorCode와 ErrorResponse로 OpenAPI 문서에 넣는다. */
abstract class ErrorResponseDocs(
    private vararg val apis: ApiErrors,
) : OpenApiCustomizer {
    override fun customise(openApi: OpenAPI) {
        ModelConverters
            .getInstance(true)
            .readAll(ErrorResponse::class.java)
            .forEach { (name, schema) -> openApi.components.addSchemas(name, schema) }
        apis.forEach { api ->
            val operation = openApi.paths[api.path]?.readOperationsMap()?.get(api.method) ?: return@forEach
            operation.responses.values.forEach { response ->
                response.content?.remove("*/*")?.let { response.content.addMediaType(APPLICATION_JSON_VALUE, it) }
            }
            api.codes.forEach { code ->
                val status = code.status.value().toString()
                operation.responses.addApiResponse(status, errorResponse(code, api.invalidField))
            }
        }
    }

    private fun errorResponse(
        code: ErrorCode,
        invalidField: ErrorResponse.FieldError?,
    ): ApiResponse {
        val fields = if (code == ErrorCode.INVALID_INPUT) listOfNotNull(invalidField) else emptyList()
        val json =
            MediaType()
                .schema(Schema<Any>().`$ref`("#/components/schemas/ErrorResponse"))
                .example(ErrorResponse.of(code, fields, "3f9a1c2b7d4e8f60"))
        return ApiResponse().description(code.message).content(Content().addMediaType(APPLICATION_JSON_VALUE, json))
    }
}
