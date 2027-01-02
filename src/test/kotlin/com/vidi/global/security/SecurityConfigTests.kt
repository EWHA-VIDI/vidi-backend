package com.vidi.global.security

import com.vidi.domain.member.entity.MemberRole
import com.vidi.domain.member.entity.MemberStatus
import com.vidi.domain.member.service.MemberAccess
import com.vidi.domain.member.service.MemberCommandService
import com.vidi.domain.member.service.MemberQueryService
import com.vidi.global.logging.TraceIdFilter
import com.vidi.support.MutableClock
import com.vidi.support.json
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.Mockito.doNothing
import org.mockito.Mockito.doReturn
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Import
import org.springframework.context.annotation.Primary
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.mock.web.MockHttpServletResponse
import org.springframework.mock.web.MockHttpSession
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.content
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController
import tools.jackson.databind.ObjectMapper
import java.time.Duration
import java.time.Instant
import java.util.Base64

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("local")
@Import(SecurityConfigTests.ProtectedTestController::class)
class SecurityConfigTests
    @Autowired
    constructor(
        private val mockMvc: MockMvc,
        private val mapper: ObjectMapper,
        private val jwtProvider: JwtProvider,
        private val jwtProperties: JwtProperties,
        private val passwordEncoder: PasswordEncoder,
    ) {
        @MockitoBean
        private lateinit var members: MemberQueryService

        @MockitoBean
        private lateinit var memberCommands: MemberCommandService

        @Autowired
        private lateinit var clock: MutableClock

        @TestConfiguration(proxyBeanMethods = false)
        class ClockConfig {
            @Bean
            @Primary
            fun mutableClock() = MutableClock(Instant.EPOCH)
        }

        @BeforeEach
        fun resetTime() {
            clock.now = Instant.parse("2026-01-01T00:00:00Z")
        }

        @Test
        fun `스웨거 응답은 enum 필드의 가능한 값을 자동으로 노출한다`() {
            val fields = "$.components.schemas.AuthSessionResponse.properties"
            mockMvc
                .perform(get("/v3/api-docs"))
                .andExpect(status().isOk)
                .andExpect(
                    jsonPath("$fields.role.enum[0]").value("ADMIN"),
                ).andExpect(
                    jsonPath("$fields.role.enum[1]").value("INVESTIGATOR"),
                ).andExpect(jsonPath("$fields.status.enum.length()").value(4))
        }

        private fun login(): Triple<MockHttpSession, String, String> {
            doReturn(42L to passwordEncoder.encode("sample")).`when`(members).credentials("demo@example.org")
            doNothing().`when`(memberCommands).recordLogin(42L)
            setStatus("ACTIVE")
            val result =
                mockMvc
                    .perform(
                        post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""{"email":"demo@example.org","password":"sample"}"""),
                    ).andExpect(status().isOk)
                    .andExpect(jsonPath("$.role").value("INVESTIGATOR"))
                    .andExpect(jsonPath("$.status").value("ACTIVE"))
                    .andExpect(jsonPath("$.data").doesNotExist())
                    .andReturn()
            val token = mapper.readTree(result.response.contentAsString).get("accessToken").asString()
            val csrf = requireNotNull(result.response.getCookie("XSRF-TOKEN")).value
            return Triple(result.request.session as MockHttpSession, token, csrf)
        }

        private fun setStatus(status: String) {
            val access = MemberAccess(42L, MemberRole.INVESTIGATOR, MemberStatus.valueOf(status), "credential-a")
            doReturn(access).`when`(members).access(42L)
        }

        @Test
        fun `비밀번호가 변경되면 이전 세션을 갱신할 수 없다`() {
            val (session, _, csrf) = login()
            val access = MemberAccess(42L, MemberRole.INVESTIGATOR, MemberStatus.ACTIVE, "credential-b")
            doReturn(access).`when`(members).access(42L)
            mockMvc
                .perform(post("/api/auth/refresh").session(session).header("X-XSRF-TOKEN", csrf))
                .andExpect(status().isUnauthorized)
        }

        @Test
        fun `토큰 만료 후 갱신하면 다시 접근하고 로그아웃 후 두 인증 수단이 모두 차단된다`() {
            val (session, token, csrf) = login()

            fun access(value: String) =
                mockMvc.perform(
                    get(PROTECTED_PATH).session(session).header(HttpHeaders.AUTHORIZATION, "Bearer $value"),
                )
            access(token).andExpect(status().isOk)
            val later = clock.instant().plus(jwtProperties.accessTokenExpiration).plusSeconds(1)
            clock.now = later
            access(token).andExpect(status().isUnauthorized).andExpect(jsonPath("$.code").value("EXPIRED_TOKEN"))
            val result =
                mockMvc
                    .perform(post("/api/auth/refresh").session(session).header("X-XSRF-TOKEN", csrf))
                    .andExpect(status().isOk)
                    .andExpect(jsonPath("$.status").value("ACTIVE"))
                    .andReturn()
            val next = mapper.readTree(result.response.contentAsString).get("accessToken").asString()
            access(next).andExpect(status().isOk)
            mockMvc
                .perform(post("/api/auth/logout").session(session).header("X-XSRF-TOKEN", csrf))
                .andExpect(status().isNoContent)
            session.isInvalid shouldBe true
            mockMvc
                .perform(get(PROTECTED_PATH).header(HttpHeaders.AUTHORIZATION, "Bearer $next"))
                .andExpect(status().isUnauthorized)
            mockMvc
                .perform(post("/api/auth/refresh").header("X-XSRF-TOKEN", csrf))
                .andExpect(status().isUnauthorized)
        }

        @Test
        fun `이메일 형식과 로그인 횟수 제한 및 제한 해제를 확인한다`() {
            fun attempt(email: String) =
                mockMvc.perform(
                    post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""{"email":"$email","password":"wrong"}"""),
                )
            attempt("invalid").andExpect(status().isBadRequest)
            repeat(5) { attempt("limit@example.org").andExpect(status().isUnauthorized) }
            attempt("LIMIT@example.org").andExpect(status().isTooManyRequests)
            clock.now = clock.instant().plus(Duration.ofMinutes(5))
            attempt("limit@example.org").andExpect(status().isUnauthorized)
        }

        @Test
        fun `같은 세션의 보호 요청은 세션 ID를 교체하지 않는다`() {
            val (session, token) = login()
            session.setNew(false)
            val originalId = session.id
            repeat(2) {
                mockMvc
                    .perform(get(PROTECTED_PATH).session(session).header(HttpHeaders.AUTHORIZATION, "Bearer $token"))
                    .andExpect(status().isOk)
                session.id shouldBe originalId
            }
        }

        @Test
        fun `정지 즉시 기존 토큰으로 보호 API를 사용할 수 없다`() {
            val (session, token) = login()
            setStatus("SUSPENDED")
            mockMvc
                .perform(get(PROTECTED_PATH).session(session).header(HttpHeaders.AUTHORIZATION, "Bearer $token"))
                .andExpect(status().isForbidden)
        }

        @Test
        fun `재발급과 로그아웃은 CSRF를 검증하고 로그아웃한 토큰은 새 세션에서도 거부한다`() {
            val (session, token, csrf) = login()
            val refresh = "/api/auth/refresh"
            val logout = "/api/auth/logout"
            val header = "X-XSRF-TOKEN"
            mockMvc.perform(post(refresh).session(session)).andExpect(status().isForbidden)
            mockMvc.perform(post(logout).session(session).header(header, "wrong")).andExpect(status().isForbidden)
            mockMvc
                .perform(post(refresh).session(session).header(header, csrf))
                .andExpect(status().isOk)
                .andExpect(jsonPath("$.accessToken").isString)
            mockMvc
                .perform(post(logout).session(session).header(header, csrf).header("X-VIDI-Login", "previous-login"))
                .andExpect(status().isNoContent)
                .andExpect(
                    org.springframework.test.web.servlet.result.MockMvcResultMatchers
                        .header()
                        .doesNotExist("Set-Cookie"),
                )
            mockMvc.perform(post("/api/auth/refresh").session(session).header(header, csrf)).andExpect(status().isOk)
            mockMvc.perform(post(logout).session(session).header(header, csrf)).andExpect(status().isNoContent)
            session.isInvalid shouldBe true
            mockMvc.perform(post(logout)).andExpect(status().isNoContent)
            mockMvc.perform(post(refresh)).andExpect(status().isUnauthorized)
            val next = login().first
            mockMvc
                .perform(get(PROTECTED_PATH).session(next).header(HttpHeaders.AUTHORIZATION, "Bearer $token"))
                .andExpect(status().isUnauthorized)
        }

        @Test
        fun `인증 실패 시 기존 세션은 유지한다`() {
            val (session, token) = login()
            mockMvc
                .perform(
                    post("/api/auth/login")
                        .session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""{"email":"demo@example.org","password":"wrong"}"""),
                ).andExpect(status().isUnauthorized)
            mockMvc
                .perform(get(PROTECTED_PATH).session(session).header(HttpHeaders.AUTHORIZATION, "Bearer $token"))
                .andExpect(status().isOk)
        }

        @Test
        fun `빈 입력은 두 필드 오류를 반환한다`() {
            mockMvc
                .perform(
                    post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""{"email":"","password":""}"""),
                ).andExpect(status().isBadRequest)
                .andExpect(jsonPath("$.errors.length()").value(2))
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
        }

        @Test
        fun `토큰 없이 보호된 API를 호출하면 UNAUTHORIZED 에러 응답을 반환한다`() {
            val response =
                mockMvc
                    .perform(get(PROTECTED_PATH))
                    .andReturn()
                    .response

            response.status shouldBe HttpStatus.UNAUTHORIZED.value()
            response.shouldBeError("UNAUTHORIZED", "인증이 필요합니다.")
        }

        @Test
        fun `유효한 토큰으로 보호된 API를 호출하면 인증된 subject로 응답한다`() {
            val (session, token) = login()

            val response =
                mockMvc
                    .perform(get(PROTECTED_PATH).session(session).header(HttpHeaders.AUTHORIZATION, "Bearer $token"))
                    .andReturn()
                    .response

            response.status shouldBe HttpStatus.OK.value()
            response.contentAsString shouldBe "42"
        }

        @Test
        fun `만료된 토큰으로 호출하면 EXPIRED_TOKEN 에러 응답을 반환한다`() {
            val token = expiredToken()

            val response =
                mockMvc
                    .perform(get(PROTECTED_PATH).header(HttpHeaders.AUTHORIZATION, "Bearer $token"))
                    .andReturn()
                    .response

            response.status shouldBe HttpStatus.UNAUTHORIZED.value()
            response.shouldBeError("EXPIRED_TOKEN", "로그인이 만료되었습니다. 다시 로그인해 주세요.")
        }

        @Test
        fun `서명이 변조된 토큰으로 호출하면 INVALID_TOKEN 에러 응답을 반환한다`() {
            val (header, payload, signature) = jwtProvider.createAccessToken("42").split(".")
            val forgedPayload = String(Base64.getUrlDecoder().decode(payload)).replace("\"42\"", "\"1\"")
            val encodedPayload = Base64.getUrlEncoder().withoutPadding().encodeToString(forgedPayload.toByteArray())
            val tampered = "$header.$encodedPayload.$signature"

            val response =
                mockMvc
                    .perform(get(PROTECTED_PATH).header(HttpHeaders.AUTHORIZATION, "Bearer $tampered"))
                    .andReturn()
                    .response

            response.status shouldBe HttpStatus.UNAUTHORIZED.value()
            response.shouldBeError("INVALID_TOKEN", "인증 정보가 올바르지 않습니다. 다시 로그인해 주세요.")
        }

        @Test
        fun `형식이 잘못된 토큰으로 호출하면 INVALID_TOKEN 에러 응답을 반환한다`() {
            val response =
                mockMvc
                    .perform(get(PROTECTED_PATH).header(HttpHeaders.AUTHORIZATION, "Bearer invalid.token.value"))
                    .andReturn()
                    .response

            response.status shouldBe HttpStatus.UNAUTHORIZED.value()
            response.shouldBeError("INVALID_TOKEN", "인증 정보가 올바르지 않습니다. 다시 로그인해 주세요.")
        }

        @Test
        fun `Bearer 형식이 아닌 Authorization 헤더는 인증하지 않는다`() {
            val (session, token) = login()

            val response =
                mockMvc
                    .perform(get(PROTECTED_PATH).session(session).header(HttpHeaders.AUTHORIZATION, "Basic $token"))
                    .andReturn()
                    .response

            response.status shouldBe HttpStatus.UNAUTHORIZED.value()
            response.shouldBeError("UNAUTHORIZED", "인증이 필요합니다.")
        }

        @Test
        fun `권한이 없는 사용자가 호출하면 FORBIDDEN 에러 응답을 반환한다`() {
            val (session, token) = login()

            val response =
                mockMvc
                    .perform(get(ADMIN_PATH).session(session).header(HttpHeaders.AUTHORIZATION, "Bearer $token"))
                    .andReturn()
                    .response

            response.status shouldBe HttpStatus.FORBIDDEN.value()
            response.shouldBeError("FORBIDDEN", "접근 권한이 없습니다.")
        }

        @Test
        fun `인증이 필요 없는 경로는 만료된 토큰이 있어도 호출한다`() {
            val response =
                mockMvc
                    .perform(get("/actuator/health").header(HttpHeaders.AUTHORIZATION, "Bearer ${expiredToken()}"))
                    .andReturn()
                    .response

            response.status shouldBe HttpStatus.OK.value()
        }

        @Test
        fun `health는 인증 없이 호출한다`() {
            val response =
                mockMvc
                    .perform(get("/actuator/health"))
                    .andReturn()
                    .response

            response.status shouldBe HttpStatus.OK.value()
        }

        @Test
        fun `PasswordEncoder는 원문을 해시로 저장하고 일치 여부를 확인한다`() {
            val encoded = passwordEncoder.encode("raw-password")

            encoded shouldNotBe "raw-password"
            passwordEncoder.matches("raw-password", encoded) shouldBe true
            passwordEncoder.matches("other-password", encoded) shouldBe false
        }

        @RestController
        class ProtectedTestController {
            @GetMapping(PROTECTED_PATH)
            fun me(
                @AuthenticationPrincipal subject: String,
            ): String = subject

            @GetMapping(ADMIN_PATH)
            @PreAuthorize("hasRole('ADMIN')")
            fun admin(
                @AuthenticationPrincipal subject: String,
            ): String = subject
        }

        private fun expiredToken(): String =
            JwtProvider(jwtProperties.copy(accessTokenExpiration = Duration.ofSeconds(-1)), clock)
                .createAccessToken("42")

        private fun MockHttpServletResponse.shouldBeError(
            code: String,
            message: String,
        ) {
            val mediaType = MediaType.parseMediaType(contentType.shouldNotBeNull())
            mediaType.isCompatibleWith(MediaType.APPLICATION_JSON) shouldBe true
            characterEncoding shouldBe Charsets.UTF_8.name()
            json("$.code") shouldBe code
            json("$.message") shouldBe message
            json("$.errors") shouldBe emptyList<Any>()
            json("$.traceId") shouldBe getHeader(TraceIdFilter.TRACE_ID_HEADER).shouldNotBeNull()
        }

        private companion object {
            const val PROTECTED_PATH = "/api/test/security/me"
            const val ADMIN_PATH = "/api/test/security/admin"
        }
    }
