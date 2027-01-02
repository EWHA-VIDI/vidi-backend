package com.vidi.domain.member.service

import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import jakarta.persistence.EntityManager
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.http.MediaType
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.mock.web.MockHttpSession
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.transaction.annotation.Transactional
import tools.jackson.databind.ObjectMapper

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class MyAccountFlowTest
    @Autowired
    constructor(
        private val mvc: MockMvc,
        private val jdbc: JdbcClient,
        private val encoder: PasswordEncoder,
        private val mapper: ObjectMapper,
        private val entityManager: EntityManager,
    ) {
        private fun member(): Long {
            jdbc
                .sql(
                    """
                    INSERT INTO member(login_id,password,name,email,organization,role,status,created_at,updated_at)
                    VALUES ('account-flow',?,'회원','account-flow@example.org','기관',
                    'INVESTIGATOR','ACTIVE','2020-01-01','2020-01-01')
                    """.trimIndent(),
                ).param(requireNotNull(encoder.encode("PreviousPass1!")))
                .update()
            return jdbc
                .sql("SELECT member_id FROM member WHERE email='account-flow@example.org'")
                .query(Long::class.java)
                .single()
        }

        private fun login(password: String = "PreviousPass1!"): Triple<MockHttpSession, String, String> {
            val result =
                mvc
                    .perform(
                        post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""{"email":"account-flow@example.org","password":"$password"}"""),
                    ).andReturn()
            result.response.status shouldBe 200
            return Triple(
                result.request.session as MockHttpSession,
                mapper.readTree(result.response.contentAsString).get("accessToken").asString(),
                result.response
                    .getCookie("XSRF-TOKEN")
                    .shouldNotBeNull()
                    .value,
            )
        }

        @Test
        fun `비밀번호 변경은 이전 세션을 차단하고 새 비밀번호 로그인과 수정 시각을 저장한다`() {
            val id = member()
            val (session, token, csrf) = login()
            val result =
                mvc
                    .perform(
                        patch("/api/me/password")
                            .session(session)
                            .header("Authorization", "Bearer $token")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""{"currentPassword":"PreviousPass1!","newPassword":"NextPassword2!"}"""),
                    ).andReturn()
                    .response
            result.status shouldBe 204
            entityManager.flush()
            entityManager.clear()
            jdbc
                .sql("SELECT last_login_at IS NOT NULL AND updated_at > '2020-01-01' FROM member WHERE member_id=?")
                .param(id)
                .query(Boolean::class.java)
                .single() shouldBe true
            mvc
                .perform(get("/api/me").session(session).header("Authorization", "Bearer $token"))
                .andReturn()
                .response.status shouldBe 401
            mvc
                .perform(post("/api/auth/refresh").session(session).header("X-XSRF-TOKEN", csrf))
                .andReturn()
                .response.status shouldBe 401
            login("NextPassword2!")
        }

        @Test
        fun `현재 비밀번호 오류와 UTF8 길이 오류는 비밀번호를 변경하지 않는다`() {
            member()
            val (session, token) = login()

            fun change(
                current: String,
                next: String,
            ) = mvc
                .perform(
                    patch("/api/me/password")
                        .session(session)
                        .header("Authorization", "Bearer $token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""{"currentPassword":"$current","newPassword":"$next"}"""),
                ).andReturn()
                .response
            change("wrong", "NextPassword2!").status shouldBe 400
            val invalid = change("PreviousPass1!", "한".repeat(24) + "Ab1!")
            invalid.status shouldBe 400
            mapper
                .readTree(invalid.contentAsString)
                .get("errors")
                .get(0)
                .get("field")
                .asString() shouldBe "newPassword"
            login()
        }

        @Test
        fun `최근 신청의 반려 사유만 반환하고 비활성 계정은 내 계정에 접근하지 못한다`() {
            val id = member()
            val (session, token) = login()
            jdbc.sql("UPDATE member SET status='REJECTED' WHERE member_id=?").param(id).update()
            for (reason in listOf("이전 사유", "최신 사유")) {
                jdbc
                    .sql(
                        """
                        INSERT INTO member_application
                        (investigator_id,pdf_url,status,reject_reason,processed_at,created_at,updated_at)
                        VALUES (?,'signup-docs/test.pdf','REJECTED',?,
                        CURRENT_TIMESTAMP(6),CURRENT_TIMESTAMP(6),CURRENT_TIMESTAMP(6))
                        """.trimIndent(),
                    ).param(id)
                    .param(reason)
                    .update()
            }
            entityManager.clear()
            val response =
                mvc
                    .perform(get("/api/me/status").session(session).header("Authorization", "Bearer $token"))
                    .andReturn()
                    .response
            response.status shouldBe 200
            mapper.readTree(response.contentAsString).get("rejectReason").asString() shouldBe "최신 사유"
            mvc
                .perform(get("/api/me").session(session).header("Authorization", "Bearer $token"))
                .andReturn()
                .response.status shouldBe 403
        }
    }
