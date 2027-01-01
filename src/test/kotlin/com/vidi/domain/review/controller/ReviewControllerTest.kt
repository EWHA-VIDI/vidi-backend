package com.vidi.domain.review.controller

import com.vidi.domain.analysis.entity.AnalysisRunStatus
import com.vidi.domain.member.entity.Member
import com.vidi.domain.review.entity.CandidateReview
import com.vidi.domain.review.entity.CandidateReviewStatus
import com.vidi.support.CandidateFixture
import com.vidi.support.call
import com.vidi.support.loginAs
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import jakarta.persistence.EntityManager
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.http.MediaType
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.transaction.annotation.Transactional
import tools.jackson.databind.JsonNode
import tools.jackson.databind.ObjectMapper
import java.time.Duration
import java.time.Instant

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("local")
@Transactional
class ReviewControllerTest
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
        fun `검토 대기 후보를 전달하면 처리자와 시각과 의견이 저장된다`() {
            val cluster = fixture.cluster()
            val review = fixture.pending(cluster)

            val (status, body) = process(cluster.id, """{"decision":"FORWARD","comment":"시간 신호 확인 요망"}""")

            status shouldBe 200
            body["reviewId"].asLong() shouldBe review.id
            body["candidateId"].asLong() shouldBe cluster.id
            body["reviewStatus"].asString() shouldBe "FORWARDED"
            body["decision"].asString() shouldBe "FORWARD"
            body["comment"].asString() shouldBe "시간 신호 확인 요망"
            body["reviewerName"].asString() shouldBe "서지안"
            with(reload(review)) {
                this.status shouldBe CandidateReviewStatus.FORWARD
                processorId shouldBe fixture.admin.id
                reason shouldBe "시간 신호 확인 요망"
                processedAt shouldBe Instant.parse(body["reviewedAt"].asString())
            }
        }

        @Test
        fun `이미 처리된 후보를 다시 처리하면 409이고 기존 결정이 남는다`() {
            val cluster = fixture.cluster()
            val review = fixture.pending(cluster)
            val first = process(cluster.id, """{"decision":"EXCLUDE","comment":"처음 의견"}""")
            first.first shouldBe 200
            first.second["reviewStatus"].asString() shouldBe "EXCLUDED"

            val (status, body) = process(cluster.id, """{"decision":"FORWARD","comment":"나중 의견"}""")

            status shouldBe 409
            body["code"].asString() shouldBe "CANDIDATE_ALREADY_REVIEWED"
            with(reload(review)) {
                this.status shouldBe CandidateReviewStatus.EXCLUDE
                reason shouldBe "처음 의견"
            }
        }

        @Test
        fun `의견이나 결과가 없거나 잘못되면 400이고 검토 대기로 남는다`() {
            val cluster = fixture.cluster()
            val review = fixture.pending(cluster)
            val tooLong = "가".repeat(1001)

            listOf(
                """{"decision":"FORWARD"}""" to "comment",
                """{"decision":"FORWARD","comment":"  "}""" to "comment",
                """{"decision":"FORWARD","comment":"$tooLong"}""" to "comment",
                """{"comment":"의견"}""" to "decision",
            ).forEach { (json, field) ->
                val (status, body) = process(cluster.id, json)
                status shouldBe 400
                body["code"].asString() shouldBe "INVALID_INPUT"
                body["errors"][0]["field"].asString() shouldBe field
            }
            listOf("\"HOLD\"", "1", "\"1\"").forEach { decision ->
                process(cluster.id, """{"decision":$decision,"comment":"의견"}""").first shouldBe 400
            }
            reload(review).status shouldBe CandidateReviewStatus.PENDING
        }

        @Test
        fun `없는 후보와 공개 전 실행의 후보는 404다`() {
            val running = fixture.cluster(status = AnalysisRunStatus.RUNNING).also(fixture::pending)

            listOf(running.id, Long.MAX_VALUE).forEach { process(it, VALID_BODY).first shouldBe 404 }
        }

        @Test
        fun `이력은 처리한 후보만 최근 검토순으로 보여주고 결과로 거른다`() {
            val older = fixture.reviewed(fixture.cluster(), CandidateReviewStatus.FORWARD)
            val newer =
                fixture.reviewed(
                    fixture.cluster(),
                    CandidateReviewStatus.EXCLUDE,
                    CandidateFixture.PROCESSED.plus(Duration.ofHours(1)),
                )
            val pending = fixture.pending(fixture.cluster())
            val created = setOf(older.id, newer.id, pending.id)

            val all = history(created)
            all.map { it["reviewId"].asLong() } shouldContainExactly listOf(newer.id, older.id)
            with(all[1]) {
                get("candidateId").asLong() shouldBe older.clusterId
                get("productName").asString() shouldBe "루미에 앰플 세럼"
                get("decision").asString() shouldBe "FORWARD"
                get("comment").asString() shouldBe "계정 반복 패턴이 뚜렷함"
                get("reviewerName").asString() shouldBe "서지안"
                get("reviewedAt").asString() shouldBe CandidateFixture.PROCESSED.toString()
            }
            history(created, "decision" to "EXCLUDE").map { it["reviewId"].asLong() } shouldContainExactly
                listOf(newer.id)
        }

        @Test
        fun `이력의 기간은 한국 날짜 기준이고 시작일과 끝일을 포함한다`() {
            // 한국 시간 11-05 00:00:00, 11-05 23:59:59, 11-06 00:00:00
            val times = listOf("2026-11-04T15:00:00Z", "2026-11-05T14:59:59Z", "2026-11-05T15:00:00Z")
            val reviews =
                times.map {
                    fixture.reviewed(fixture.cluster(), CandidateReviewStatus.FORWARD, Instant.parse(it)).id
                }
            val created = reviews.toSet()

            fun ids(vararg params: Pair<String, String>) = history(created, *params).map { it["reviewId"].asLong() }

            ids("from" to "2026-11-05", "to" to "2026-11-05") shouldContainExactly listOf(reviews[1], reviews[0])
            ids("from" to "2026-11-06") shouldContainExactly listOf(reviews[2])
            ids("to" to "2026-11-04") shouldContainExactly emptyList()
        }

        @Test
        fun `이력 조건이 올바르지 않으면 400과 필드를 알려준다`() {
            listOf(
                listOf("decision" to "PENDING") to "decision",
                listOf("from" to "2026/11/05") to "from",
                listOf("from" to "2026-11-06", "to" to "2026-11-05") to "to",
                listOf("from" to "+99999-01-01") to "from",
                listOf("to" to "+999999999-12-31") to "to",
                listOf("size" to "101") to "size",
                listOf("page" to "-1") to "page",
                listOf("page" to "1000001") to "page",
            ).forEach { (params, field) ->
                val (status, body) = request(historyRequest(*params.toTypedArray()), fixture.admin)
                status shouldBe 400
                body["code"].asString() shouldBe "INVALID_INPUT"
                body["errors"][0]["field"].asString() shouldBe field
            }
        }

        @Test
        fun `조사관은 403이고 토큰이 없으면 401이며 검토는 바뀌지 않는다`() {
            val cluster = fixture.cluster()
            val review = fixture.pending(cluster)

            listOf(fixture.investigator to 403, null to 401).forEach { (member, expected) ->
                process(cluster.id, VALID_BODY, member).first shouldBe expected
                request(historyRequest(), member).first shouldBe expected
            }
            reload(review).status shouldBe CandidateReviewStatus.PENDING
        }

        @Test
        fun `API 문서에 이미 처리된 후보 오류가 나온다`() {
            val doc = mockMvc.call(mapper, get("/v3/api-docs")).second
            val operation = doc["paths"]["/api/candidates/{candidateId}/review"]["post"]

            val conflict = operation["responses"]["409"]["content"]["application/json"]["example"]
            conflict["code"].asString() shouldBe "CANDIDATE_ALREADY_REVIEWED"
            operation["parameters"].toList().map { it["name"].asString() } shouldContainExactly listOf("candidateId")
        }

        private fun process(
            candidateId: Long,
            json: String,
            member: Member? = fixture.admin,
        ) = request(
            post("/api/candidates/$candidateId/review").contentType(MediaType.APPLICATION_JSON).content(json),
            member,
        )

        // 로컬 DB에 남은 데이터는 빼고 테스트가 만든 검토만 본다.
        private fun history(
            created: Set<Long>,
            vararg params: Pair<String, String>,
        ): List<JsonNode> {
            fun page(number: Int): JsonNode {
                val builder = historyRequest("page" to "$number", "size" to "100", *params)
                val (status, body) = request(builder, fixture.admin)
                status shouldBe 200
                return body
            }
            val first = page(0)
            val pages = listOf(first) + (1 until first["totalPages"].asInt()).map(::page)
            return pages.flatMap { it["content"].toList() }.filter { it["reviewId"].asLong() in created }
        }

        private fun historyRequest(vararg params: Pair<String, String>): MockHttpServletRequestBuilder =
            get("/api/admin/reviews").also { builder ->
                params.forEach { (name, value) -> builder.param(name, value) }
            }

        private fun request(
            builder: MockHttpServletRequestBuilder,
            member: Member?,
        ): Pair<Int, JsonNode> {
            entityManager.flush()
            entityManager.clear()
            member?.let(builder::loginAs)
            return mockMvc.call(mapper, builder)
        }

        private fun reload(review: CandidateReview): CandidateReview {
            entityManager.flush()
            entityManager.clear()
            return entityManager.find(CandidateReview::class.java, review.id)
        }

        private companion object {
            const val VALID_BODY = """{"decision":"FORWARD","comment":"의견"}"""
        }
    }
