package com.vidi

import com.jayway.jsonpath.JsonPath
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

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
            mockMvc
                .perform(get("/v3/api-docs"))
                .andExpect(status().isOk)
                .andExpect(jsonPath("$.openapi").exists())
        }

        @Test
        fun `인증 문서는 로그인 오류와 세션 갱신 조건 및 본문 없는 로그아웃을 명시한다`() {
            val response = mockMvc.perform(get("/v3/api-docs")).andReturn().response
            val doc = JsonPath.parse(response.getContentAsString(Charsets.UTF_8))
            val login = "$.paths['/api/auth/login'].post"
            val refresh = "$.paths['/api/auth/refresh'].post"
            val logout = "$.paths['/api/auth/logout'].post"
            val json = "content['application/json']"
            val sessionRef = "#/components/schemas/AuthSessionResponse"
            doc.read<String>("$login.responses['200'].$json.schema['\$ref']") shouldBe sessionRef
            doc.read<String>("$refresh.responses['200'].$json.schema['\$ref']") shouldBe sessionRef
            doc.read<String>("$login.summary") shouldBe "이메일 로그인"
            doc.read<String>("$login.responses['429'].$json.example.code") shouldBe "LOGIN_RATE_LIMITED"
            doc.read<String>("$login.responses['400'].$json.example.errors[0].field") shouldBe "email"
            doc.read<List<String>>("$refresh.parameters[*].name").toSet() shouldBe setOf("VIDI_SESSION", "X-XSRF-TOKEN")
            doc.read<String>("$refresh.responses['403'].$json.example.code") shouldBe "FORBIDDEN"
            doc.read<Map<String, Any>>("$logout.responses['204']").containsKey("content") shouldBe false
        }

        @Test
        fun `인증 DTO의 필수 필드가 OpenAPI에 유지된다`() {
            val response = mockMvc.perform(get("/v3/api-docs")).andReturn().response
            val doc = JsonPath.parse(response.getContentAsString(Charsets.UTF_8))
            val schemas = "$.components.schemas"
            doc.read<List<String>>("$schemas.LoginRequest.required").toSet() shouldBe setOf("email", "password")
            val required = doc.read<List<String>>("$schemas.AuthSessionResponse.required")
            required.toSet() shouldBe setOf("accessToken", "role", "status")
        }

        @Test
        fun `문서 외 경로는 기본 인증을 유지한다`() {
            mockMvc
                .perform(get("/api/private"))
                .andExpect(status().isUnauthorized)
        }
    }
