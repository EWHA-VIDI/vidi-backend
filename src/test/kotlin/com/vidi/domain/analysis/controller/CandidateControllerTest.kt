package com.vidi.domain.analysis.controller

import com.vidi.domain.analysis.entity.AnalysisRunStatus
import com.vidi.domain.member.entity.Member
import com.vidi.domain.review.entity.CandidateReviewStatus
import com.vidi.support.CandidateFixture
import com.vidi.support.call
import com.vidi.support.loginAs
import io.kotest.matchers.collections.shouldContainAll
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import jakarta.persistence.EntityManager
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.transaction.annotation.Transactional
import tools.jackson.databind.JsonNode
import tools.jackson.databind.ObjectMapper
import java.time.Duration

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("local")
@Transactional
class CandidateControllerTest
    @Autowired
    constructor(
        private val mockMvc: MockMvc,
        private val mapper: ObjectMapper,
        private val entityManager: EntityManager,
    ) {
        private lateinit var fixture: CandidateFixture

        @BeforeEach
        fun setUp() {
            fixture = CandidateFixture(entityManager)
        }

        @Test
        fun `목록은 끝난 실행의 후보만 점수순, 동점이면 최근 탐지순으로 보여준다`() {
            val low = fixture.cluster("0.4000").also(fixture::pending)
            // ID 순서로는 통과하지 못하게 최근에 탐지한 후보를 먼저 만든다.
            val newer = fixture.cluster("0.9200", CandidateFixture.FINISHED.plus(Duration.ofDays(1)))
            fixture.reviewed(newer, CandidateReviewStatus.FORWARD)
            val older = fixture.cluster("0.9200").also(fixture::pending)
            val excluded = fixture.cluster("0.5000")
            fixture.reviewed(excluded, CandidateReviewStatus.EXCLUDE)
            val running = fixture.cluster("0.9900", status = AnalysisRunStatus.RUNNING).also(fixture::pending)
            val failed = fixture.cluster("0.9900", status = AnalysisRunStatus.FAILED).also(fixture::pending)
            val created = listOf(low, older, newer, excluded, running, failed).map { it.id }.toSet()

            val all = candidates(created)
            all.map { it["candidateId"].asLong() } shouldContainExactly
                listOf(newer.id, older.id, excluded.id, low.id)
            all.map { it["reviewStatus"].asString() } shouldContainExactly
                listOf("FORWARDED", "PENDING", "EXCLUDED", "PENDING")
            with(all[1]) {
                get("productId").asLong() shouldBe fixture.product.id
                get("productName").asString() shouldBe "루미에 앰플 세럼"
                get("score").asInt() shouldBe 92
                get("commentCount").asInt() shouldBe 37
                get("accountCount").asInt() shouldBe 11
                get("detectedAt").asString() shouldBe CandidateFixture.FINISHED.toString()
            }
            candidates(created, "PENDING").map { it["candidateId"].asLong() } shouldContainExactly
                listOf(older.id, low.id)
            candidates(created, "FORWARDED").map { it["candidateId"].asLong() } shouldContainExactly listOf(newer.id)
            candidates(created, "EXCLUDED").map { it["candidateId"].asLong() } shouldContainExactly
                listOf(excluded.id)
        }

        @Test
        fun `목록은 페이지 정보를 함께 내려준다`() {
            repeat(2) { fixture.cluster().also(fixture::pending) }

            val body = ok(BASE_PATH, "size" to "1", "page" to "1")

            body["content"].size() shouldBe 1
            body["page"].asInt() shouldBe 1
            body["size"].asInt() shouldBe 1
            body["totalPages"].asLong() shouldBe body["totalElements"].asLong()
            ok(BASE_PATH)["size"].asInt() shouldBe 20
        }

        @Test
        fun `조사관은 403이고 토큰이 없으면 401이다`() {
            request(BASE_PATH, fixture.investigator).first shouldBe 403
            request(BASE_PATH, null).first shouldBe 401
        }

        @Test
        fun `상태와 페이지 값이 올바르지 않으면 400과 필드를 알려준다`() {
            listOf(
                "status" to "FORWARD",
                "page" to "-1",
                "page" to "1000001",
                "size" to "0",
                "size" to "101",
            ).forEach { param ->
                val (status, body) = request(BASE_PATH, fixture.admin, param)
                status shouldBe 400
                body["code"].asString() shouldBe "INVALID_INPUT"
                body["errors"][0]["field"].asString() shouldBe param.first
            }
        }

        @Test
        fun `가장 큰 페이지 번호와 크기로 조회해도 빈 목록이다`() {
            ok(BASE_PATH, "page" to "1000000", "size" to "100")["content"].size() shouldBe 0
        }

        @Test
        fun `API 문서에 필수 필드와 오류 응답이 나온다`() {
            val doc = mockMvc.call(mapper, get("/v3/api-docs")).second
            val list = doc["paths"][BASE_PATH]["get"]

            list["summary"].asString() shouldBe "탐지 후보 목록 조회"
            val forbidden = list["responses"]["403"]["content"]["application/json"]["example"]
            forbidden["code"].asString() shouldBe "FORBIDDEN"
            list["responses"]["200"]["content"].has("application/json") shouldBe true
            val schema = doc["components"]["schemas"]["CandidateSummaryResponse"]
            schema["required"].toList().map { it.asString() } shouldContainAll
                listOf("candidateId", "score", "reviewStatus")
        }

        // 로컬 DB에 남은 데이터는 빼고 테스트가 만든 후보만 본다.
        private fun candidates(
            created: Set<Long>,
            status: String? = null,
        ): List<JsonNode> {
            val params = listOfNotNull("size" to "100", status?.let { "status" to it }).toTypedArray()
            val first = ok(BASE_PATH, *params)
            val rest = (1 until first["totalPages"].asInt()).map { ok(BASE_PATH, "page" to "$it", *params) }
            return (listOf(first) + rest)
                .flatMap { it["content"].toList() }
                .filter { it["candidateId"].asLong() in created }
        }

        private fun ok(
            path: String,
            vararg params: Pair<String, String>,
        ): JsonNode {
            val (status, body) = request(path, fixture.admin, *params)
            status shouldBe 200
            return body
        }

        private fun request(
            path: String,
            member: Member?,
            vararg params: Pair<String, String>,
        ): Pair<Int, JsonNode> {
            entityManager.flush()
            entityManager.clear()
            val builder = get(path)
            params.forEach { (name, value) -> builder.param(name, value) }
            member?.let(builder::loginAs)
            return mockMvc.call(mapper, builder)
        }

        private companion object {
            const val BASE_PATH = "/api/admin/candidates"
        }
    }
