package com.vidi.global.logging

import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.slf4j.MDC
import org.springframework.core.Ordered
import org.springframework.core.annotation.Order
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter
import java.util.UUID

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
class TraceIdFilter : OncePerRequestFilter() {
    // 에러 디스패치도 요청에 저장한 traceId를 다시 써서 같은 요청 로그로 남긴다.
    override fun shouldNotFilterErrorDispatch(): Boolean = false

    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain,
    ) {
        val traceId = resolveTraceId(request)
        request.setAttribute(TRACE_ID_ATTRIBUTE, traceId)
        response.setHeader(TRACE_ID_HEADER, traceId)
        MDC.put(TRACE_ID_KEY, traceId)
        try {
            filterChain.doFilter(request, response)
        } finally {
            MDC.remove(TRACE_ID_KEY)
        }
    }

    private fun resolveTraceId(request: HttpServletRequest): String =
        request.getAttribute(TRACE_ID_ATTRIBUTE) as? String
            ?: request.getHeader(TRACE_ID_HEADER)?.takeIf { TRACE_ID_PATTERN.matches(it) }
            ?: newTraceId()

    private fun newTraceId(): String =
        UUID
            .randomUUID()
            .toString()
            .replace("-", "")
            .take(GENERATED_LENGTH)

    companion object {
        const val TRACE_ID_HEADER = "X-Trace-Id"
        const val TRACE_ID_KEY = "traceId"
        private val TRACE_ID_ATTRIBUTE = "${TraceIdFilter::class.java.name}.traceId"
        private val TRACE_ID_PATTERN = Regex("^[A-Za-z0-9-]{8,64}$")
        private const val GENERATED_LENGTH = 16
    }
}
