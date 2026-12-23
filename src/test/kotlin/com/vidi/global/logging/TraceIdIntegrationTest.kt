package com.vidi.global.logging

import com.jayway.jsonpath.JsonPath
import com.vidi.global.error.BusinessException
import com.vidi.global.error.ErrorCode
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldContain
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.boot.test.system.CapturedOutput
import org.springframework.boot.test.system.OutputCaptureExtension
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Import
import org.springframework.security.config.Customizer.withDefaults
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.web.SecurityFilterChain
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.header
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController

@WebMvcTest(controllers = [TraceIdIntegrationTest.TraceTestController::class])
@Import(TraceIdIntegrationTest.TraceTestController::class, TraceIdIntegrationTest.TestSecurityConfig::class)
@ExtendWith(OutputCaptureExtension::class)
class TraceIdIntegrationTest
    @Autowired
    constructor(
        private val mockMvc: MockMvc,
    ) {
        @Test
        fun `에러 응답의 traceId는 응답 헤더와 같고 그 값으로 요청 로그를 찾을 수 있다`(output: CapturedOutput) {
            val response =
                mockMvc
                    .perform(get("/test/trace/business"))
                    .andExpect(status().isNotFound)
                    .andReturn()
                    .response
            val traceId = response.getHeader(TraceIdFilter.TRACE_ID_HEADER)

            traceId shouldNotBe null
            JsonPath.read<String>(response.contentAsString, "$.traceId") shouldBe traceId
            output.out.lines().single { it.contains("[$traceId]") } shouldContain "BusinessException: code=NOT_FOUND"
        }

        @Test
        fun `형식이 맞는 X-Trace-Id 헤더는 에러 응답의 traceId로 이어진다`() {
            mockMvc
                .perform(get("/test/trace/business").header(TraceIdFilter.TRACE_ID_HEADER, CLIENT_TRACE_ID))
                .andExpect(header().string(TraceIdFilter.TRACE_ID_HEADER, CLIENT_TRACE_ID))
                .andExpect(jsonPath("$.traceId").value(CLIENT_TRACE_ID))
        }

        @Test
        fun `Spring Security가 막은 요청에도 traceId 헤더가 붙는다`() {
            mockMvc
                .perform(get("/test/private"))
                .andExpect(status().isUnauthorized)
                .andExpect(header().exists(TraceIdFilter.TRACE_ID_HEADER))
        }

        @RestController
        class TraceTestController {
            @GetMapping("/test/trace/business")
            fun business(): Unit = throw BusinessException(ErrorCode.NOT_FOUND)

            @GetMapping("/test/private")
            fun private(): Unit = Unit
        }

        @TestConfiguration
        @EnableWebSecurity
        class TestSecurityConfig {
            @Bean
            fun testSecurityFilterChain(http: HttpSecurity): SecurityFilterChain =
                http
                    .authorizeHttpRequests { auth ->
                        auth.requestMatchers("/test/trace/**").permitAll()
                        auth.anyRequest().authenticated()
                    }.httpBasic(withDefaults())
                    .build()
        }

        companion object {
            const val CLIENT_TRACE_ID = "client-trace-0001"
        }
    }
