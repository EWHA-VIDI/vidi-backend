package com.vidi

import com.vidi.support.json
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.http.HttpStatus
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("local")
class LocalOpenApiAccessTests
    @Autowired
    constructor(
        private val mockMvc: MockMvc,
    ) {
        @Test
        fun `로컬 OpenAPI는 인증 없이 읽는다`() {
            val response =
                mockMvc
                    .perform(get("/v3/api-docs"))
                    .andReturn()
                    .response

            response.status shouldBe HttpStatus.OK.value()
            response.json("$.openapi").shouldNotBeNull()
        }

        @Test
        fun `문서 외 경로는 기본 인증을 유지한다`() {
            val response =
                mockMvc
                    .perform(get("/api/private"))
                    .andReturn()
                    .response

            response.status shouldBe HttpStatus.UNAUTHORIZED.value()
        }
    }
