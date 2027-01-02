package com.vidi.global.config

import com.vidi.global.logging.TraceIdFilter
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options

@SpringBootTest(properties = ["vidi.cors.allowed-origins=http://localhost:5173"])
@AutoConfigureMockMvc
@ActiveProfiles("local")
class CorsConfigTests
    @Autowired
    constructor(
        private val mockMvc: MockMvc,
    ) {
        @Test
        fun `로컬 FE 주소의 preflight 요청은 인증 없이 허용한다`() {
            val response =
                mockMvc
                    .perform(
                        options("/api/any")
                            .header(HttpHeaders.ORIGIN, LOCAL_FE_ORIGIN)
                            .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST")
                            .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "Authorization, Content-Type"),
                    ).andReturn()
                    .response

            response.status shouldBe HttpStatus.OK.value()
            response.getHeader(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN) shouldBe LOCAL_FE_ORIGIN
            response.getHeader(HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS) shouldBe "true"
        }

        @Test
        fun `허용하지 않은 주소의 preflight 요청은 거부한다`() {
            val response =
                mockMvc
                    .perform(
                        options("/api/any")
                            .header(HttpHeaders.ORIGIN, "https://evil.example.com")
                            .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"),
                    ).andReturn()
                    .response

            response.status shouldBe HttpStatus.FORBIDDEN.value()
            response.getHeader(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN).shouldBeNull()
        }

        @Test
        fun `로컬 FE 주소의 일반 요청 응답에도 CORS 헤더를 포함한다`() {
            val response =
                mockMvc
                    .perform(get("/actuator/health").header(HttpHeaders.ORIGIN, LOCAL_FE_ORIGIN))
                    .andReturn()
                    .response

            response.status shouldBe HttpStatus.OK.value()
            response.getHeader(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN) shouldBe LOCAL_FE_ORIGIN
        }

        @Test
        fun `로컬 FE가 X-Trace-Id 요청 헤더를 보내는 preflight를 허용한다`() {
            val response =
                mockMvc
                    .perform(
                        options("/api/any")
                            .header(HttpHeaders.ORIGIN, LOCAL_FE_ORIGIN)
                            .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET")
                            .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, TraceIdFilter.TRACE_ID_HEADER),
                    ).andReturn()
                    .response

            response.status shouldBe HttpStatus.OK.value()
            response.getHeader(HttpHeaders.ACCESS_CONTROL_ALLOW_HEADERS) shouldBe TraceIdFilter.TRACE_ID_HEADER
        }

        @Test
        fun `로컬 FE가 X-Trace-Id 응답 헤더를 읽을 수 있게 공개한다`() {
            val response =
                mockMvc
                    .perform(get("/actuator/health").header(HttpHeaders.ORIGIN, LOCAL_FE_ORIGIN))
                    .andReturn()
                    .response

            response.status shouldBe HttpStatus.OK.value()
            response.getHeader(TraceIdFilter.TRACE_ID_HEADER).shouldNotBeNull()
            response.getHeader(HttpHeaders.ACCESS_CONTROL_EXPOSE_HEADERS) shouldBe TraceIdFilter.TRACE_ID_HEADER
        }

        private companion object {
            const val LOCAL_FE_ORIGIN = "http://localhost:5173"
        }
    }
