package com.vidi.global.logging

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldMatch
import jakarta.servlet.FilterChain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.slf4j.MDC
import org.springframework.mock.web.MockHttpServletRequest
import org.springframework.mock.web.MockHttpServletResponse

class TraceIdFilterTest {
    private val filter = TraceIdFilter()

    @AfterEach
    fun clearMdc() {
        MDC.clear()
    }

    @Test
    fun `헤더가 없으면 traceId를 만들어 MDC와 응답 헤더에 넣고 요청 후 MDC를 지운다`() {
        val response = MockHttpServletResponse()
        var traceIdInChain: String? = null

        filter.doFilter(MockHttpServletRequest(), response) { _, _ ->
            traceIdInChain = MDC.get(TraceIdFilter.TRACE_ID_KEY)
        }

        val headerTraceId = response.getHeader(TraceIdFilter.TRACE_ID_HEADER)
        headerTraceId shouldNotBe null
        headerTraceId!! shouldMatch Regex("[0-9a-f]{16}")
        traceIdInChain shouldBe headerTraceId
        MDC.get(TraceIdFilter.TRACE_ID_KEY) shouldBe null
    }

    @Test
    fun `요청마다 다른 traceId를 만든다`() {
        val first = MockHttpServletResponse()
        val second = MockHttpServletResponse()

        filter.doFilter(MockHttpServletRequest(), first, NO_OP_CHAIN)
        filter.doFilter(MockHttpServletRequest(), second, NO_OP_CHAIN)

        first.getHeader(TraceIdFilter.TRACE_ID_HEADER) shouldNotBe second.getHeader(TraceIdFilter.TRACE_ID_HEADER)
    }

    @Test
    fun `형식이 맞는 X-Trace-Id 헤더는 그대로 사용한다`() {
        val request = MockHttpServletRequest().apply { addHeader(TraceIdFilter.TRACE_ID_HEADER, VALID_TRACE_ID) }
        val response = MockHttpServletResponse()
        var traceIdInChain: String? = null

        filter.doFilter(request, response) { _, _ -> traceIdInChain = MDC.get(TraceIdFilter.TRACE_ID_KEY) }

        traceIdInChain shouldBe VALID_TRACE_ID
        response.getHeader(TraceIdFilter.TRACE_ID_HEADER) shouldBe VALID_TRACE_ID
    }

    @Test
    fun `형식이 맞지 않는 X-Trace-Id 헤더는 새 traceId로 바꾼다`() {
        val invalidTraceIds =
            listOf("short", "a".repeat(65), "trace id with space", "abc12345\nforged-log", "추적아이디12345")

        invalidTraceIds.forEach { invalid ->
            val request = MockHttpServletRequest().apply { addHeader(TraceIdFilter.TRACE_ID_HEADER, invalid) }
            val response = MockHttpServletResponse()

            filter.doFilter(request, response, NO_OP_CHAIN)

            response.getHeader(TraceIdFilter.TRACE_ID_HEADER)!! shouldMatch Regex("[0-9a-f]{16}")
        }
    }

    @Test
    fun `요청 처리 중 예외가 나도 MDC를 지운다`() {
        shouldThrow<IllegalStateException> {
            filter.doFilter(MockHttpServletRequest(), MockHttpServletResponse()) { _, _ -> error("boom") }
        }

        MDC.get(TraceIdFilter.TRACE_ID_KEY) shouldBe null
    }

    companion object {
        const val VALID_TRACE_ID = "client-trace-0001"
        val NO_OP_CHAIN = FilterChain { _, _ -> }
    }
}
