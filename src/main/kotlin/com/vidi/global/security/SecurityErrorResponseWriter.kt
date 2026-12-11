package com.vidi.global.security

import com.vidi.global.error.ErrorCode
import com.vidi.global.logging.TraceIdFilter
import com.vidi.global.response.ErrorResponse
import jakarta.servlet.http.HttpServletResponse
import org.slf4j.MDC
import org.springframework.http.MediaType
import org.springframework.stereotype.Component
import tools.jackson.databind.ObjectMapper

@Component
class SecurityErrorResponseWriter(
    private val objectMapper: ObjectMapper,
) {
    fun write(
        response: HttpServletResponse,
        errorCode: ErrorCode,
    ) {
        response.status = errorCode.status.value()
        response.contentType = MediaType.APPLICATION_JSON_VALUE
        response.characterEncoding = Charsets.UTF_8.name()
        val body = ErrorResponse.of(errorCode, traceId = MDC.get(TraceIdFilter.TRACE_ID_KEY))
        objectMapper.writeValue(response.outputStream, body)
    }
}
