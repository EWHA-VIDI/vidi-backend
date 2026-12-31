package com.vidi.domain.analysis.controller

import com.vidi.domain.analysis.entity.AnalysisRunStatus
import com.vidi.domain.analysis.entity.ClusterSignal
import com.vidi.domain.analysis.entity.SignalType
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
import java.math.BigDecimal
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
        fun `검토 대기 후보의 상세는 수정할 수 있고 공개된 같은 제품 후보만 보여준다`() {
            val cluster = fixture.cluster("0.7800").also(fixture::pending)
            val sibling = fixture.cluster().also(fixture::pending)
            fixture.cluster(status = AnalysisRunStatus.RUNNING).also(fixture::pending)
            fixture.cluster(product = fixture.otherProduct).also(fixture::pending)
            fixture.persist(ClusterSignal(cluster, SignalType.CROSS_VIDEO, BigDecimal("0.8100")))

            val body = ok("$BASE_PATH/${cluster.id}")

            body["score"].asInt() shouldBe 78
            body["detectedAt"].asString() shouldBe CandidateFixture.FINISHED.toString()
            body["reviewStatus"].asString() shouldBe "PENDING"
            body["readOnly"].asBoolean() shouldBe false
            body["review"].isNull shouldBe true
            body["sameProductClusters"].toList().map { it["candidateId"].asLong() } shouldContainExactly
                listOf(sibling.id)
            body["signals"]["account"]["score"].asInt() shouldBe 81
            body["graph"]["moreVideoCount"].asInt() shouldBe 0
        }

        @Test
        fun `처리한 후보의 상세는 읽기 전용이고 검토 결과를 보여준다`() {
            val cluster = fixture.cluster()
            val review = fixture.reviewed(cluster, CandidateReviewStatus.EXCLUDE)

            val body = ok("$BASE_PATH/${cluster.id}")

            body["reviewStatus"].asString() shouldBe "EXCLUDED"
            body["readOnly"].asBoolean() shouldBe true
            with(body["review"]) {
                get("reviewId").asLong() shouldBe review.id
                get("decision").asString() shouldBe "EXCLUDE"
                get("comment").asString() shouldBe "계정 반복 패턴이 뚜렷함"
                get("reviewerName").asString() shouldBe "서지안"
                get("reviewedAt").asString() shouldBe CandidateFixture.PROCESSED.toString()
            }
        }

        @Test
        fun `없는 후보와 공개 전 실행의 후보는 404다`() {
            val running = fixture.cluster(status = AnalysisRunStatus.RUNNING).also(fixture::pending)

            listOf(running.id, Long.MAX_VALUE).forEach { id ->
                val (status, body) = request("$BASE_PATH/$id", fixture.admin)
                status shouldBe 404
                body["code"].asString() shouldBe "NOT_FOUND"
            }
        }

        @Test
        fun `조사관은 403이고 토큰이 없으면 401이다`() {
            listOf(BASE_PATH, "$BASE_PATH/1").forEach { path ->
                request(path, fixture.investigator).first shouldBe 403
                request(path, null).first shouldBe 401
            }
        }

        @Test
        fun `상태와 페이지 값이 올바르지 않으면 400과 필드를 알려준다`() {
            listOf("status" to "FORWARD", "page" to "-1", "size" to "0", "size" to "101").forEach { param ->
                val (status, body) = request(BASE_PATH, fixture.admin, param)
                status shouldBe 400
                body["code"].asString() shouldBe "INVALID_INPUT"
                body["errors"][0]["field"].asString() shouldBe param.first
            }
        }

        @Test
        fun `API 문서에 필수 필드와 오류 응답이 나온다`() {
            val doc = mockMvc.call(mapper, get("/v3/api-docs")).second
            val detail = doc["paths"]["$BASE_PATH/{candidateId}"]["get"]

            detail["summary"].asString() shouldBe "탐지 후보 상세 조회"
            val notFound = detail["responses"]["404"]["content"]["application/json"]["example"]
            notFound["code"].asString() shouldBe "NOT_FOUND"
            detail["responses"]["200"]["content"].has("application/json") shouldBe true
            val schema = doc["components"]["schemas"]["CandidateDetailResponse"]
            schema["required"].toList().map { it.asString() } shouldContainAll
                listOf("candidateId", "signals", "graph")
        }

        // 로컬 DB에 남은 데이터는 빼고 테스트가 만든 후보만 본다.
        private fun candidates(
            created: Set<Long>,
            status: String? = null,
        ): List<JsonNode> {
            val params = listOfNotNull("size" to "100", status?.let { "status" to it })
            return ok(BASE_PATH, *params.toTypedArray())["content"]
                .toList()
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
