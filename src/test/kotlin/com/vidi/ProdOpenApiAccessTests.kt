package com.vidi

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.context.ApplicationContext
import org.springframework.core.env.Environment
import org.springframework.http.HttpStatus
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get

@SpringBootTest(
    properties = [
        "spring.config.import=optional:file:.env[.properties]",
        "vidi.security.jwt.secret=test-only-jwt-secret-that-is-at-least-32-bytes",
        // 운영 URL은 RDS 인증서 검증(sslMode=VERIFY_IDENTITY)을 켜서 로컬·CI MySQL에 붙지 못한다. 접속 주소만 바꾼다.
        "spring.datasource.url=jdbc:mysql://\${DB_HOST:127.0.0.1}:\${DB_PORT:3307}/vidi" +
            "?connectionTimeZone=UTC&forceConnectionTimeZoneToSession=true",
    ],
)
@AutoConfigureMockMvc
@ActiveProfiles("prod")
class ProdOpenApiAccessTests
    @Autowired
    constructor(
        private val mockMvc: MockMvc,
        private val context: ApplicationContext,
        private val environment: Environment,
    ) {
        @Test
        fun `운영에서는 문서와 로컬 인증 예외를 활성화하지 않는다`() {
            environment.getProperty("springdoc.api-docs.enabled", Boolean::class.java) shouldBe false
            environment.getProperty("springdoc.swagger-ui.enabled", Boolean::class.java) shouldBe false
            context.containsBean("localOpenApiSecurity") shouldBe false
            val response =
                mockMvc
                    .perform(get("/v3/api-docs"))
                    .andReturn()
                    .response

            response.status shouldBe HttpStatus.UNAUTHORIZED.value()
        }
    }
