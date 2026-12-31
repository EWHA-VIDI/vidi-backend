package com.vidi.domain.investigation.controller

import com.vidi.domain.analysis.entity.SuspectCluster
import com.vidi.domain.investigation.entity.CandidateFeedback
import com.vidi.domain.investigation.entity.CandidateInvestigation
import com.vidi.domain.investigation.entity.InvestigationResult
import com.vidi.domain.member.entity.Member
import com.vidi.domain.review.entity.CandidateReviewStatus
import com.vidi.support.CandidateFixture
import com.vidi.support.call
import com.vidi.support.loginAs
import io.kotest.matchers.collections.shouldContainAll
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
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
import java.time.Instant

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("local")
@Transactional
class FeedbackControllerTest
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
        fun `같은 조사관이 여러 번 보내면 덮어쓰지 않고 모두 쌓인다`() {
            val cluster = forwarded()

            val (firstStatus, first) = send(cluster.id, "근거를 찾기 어렵습니다.")
            val (secondStatus, second) = send(cluster.id, "시간 신호를 다시 봐 주세요.")

            firstStatus shouldBe 201
            secondStatus shouldBe 201
            first["candidateId"].asLong() shouldBe cluster.id
            first["content"].asString() shouldBe "근거를 찾기 어렵습니다."
            val saved = feedbacks("candidateId" to "${cluster.id}")["content"].toList()
            saved.map { it["feedbackId"].asLong() } shouldContainExactlyInAnyOrder
                listOf(first["feedbackId"].asLong(), second["feedbackId"].asLong())
            saved.map { it["createdAt"].asString() } shouldContainExactlyInAnyOrder
                listOf(first["createdAt"].asString(), second["createdAt"].asString())
        }

        @Test
        fun `작성자는 토큰의 조사관으로 저장된다`() {
            val cluster = forwarded()
            val other =
                fixture.persist(Member("fixture-other", "{bcrypt}hash", "이조사", "other@example.com", "테스트 기관"))

            request(post(sendPath(cluster.id)).json(content("의견")), other).first shouldBe 201

            val saved = feedbacks("candidateId" to "${cluster.id}")["content"].toList()
            saved.map { it["investigatorName"].asString() } shouldContainExactlyInAnyOrder listOf("이조사")
        }

        @Test
        fun `1000자까지 보낼 수 있다`() {
            send(forwarded().id, "가".repeat(1000)).first shouldBe 201
        }

        @Test
        fun `전달되지 않은 후보와 없는 후보에는 똑같이 404다`() {
            val pending = fixture.cluster().also(fixture::pending)
            val excluded = fixture.cluster()
            fixture.reviewed(excluded, CandidateReviewStatus.EXCLUDE)

            listOf(pending.id, excluded.id, Long.MAX_VALUE).forEach { id ->
                val (status, body) = send(id, "의견")
                status shouldBe 404
                body["code"].asString() shouldBe "NOT_FOUND"
            }
        }

        @Test
        fun `의견이 없거나 공백뿐이거나 1000자를 넘으면 400이다`() {
            val id = forwarded().id
            listOf("{}", content("  \n"), content("가".repeat(1001))).forEach { json ->
                val (status, body) = request(post(sendPath(id)).json(json), fixture.investigator)
                status shouldBe 400
                body["code"].asString() shouldBe "INVALID_INPUT"
                body["errors"][0]["field"].asString() shouldBe "content"
            }
        }

        @Test
        fun `목록은 최신순이고 후보로 거를 수 있으며 조사 결과를 보여주지 않는다`() {
            val cluster = forwarded()
            val other = forwarded()
            val old = feedback(cluster, "첫 의견", RECEIVED)
            val latest = feedback(cluster, "셋째 의견", RECEIVED.plusSeconds(2))
            val middle = feedback(other, "둘째 의견", RECEIVED.plusSeconds(1))
            val sameTime = feedback(cluster, "첫 의견과 같은 시각", RECEIVED)
            val created = listOf(old, latest, middle, sameTime)

            // 로컬 DB에 남은 피드백 때문에 뒤 페이지로 밀려도 찾는다.
            val first = feedbacks("size" to "100")
            val rest = (1 until first["totalPages"].asInt()).map { feedbacks("size" to "100", "page" to "$it") }
            val all = (listOf(first) + rest).flatMap { it["content"].toList() }.map { it["feedbackId"].asLong() }
            all.filter { it in created } shouldContainExactly listOf(latest, middle, sameTime, old)

            val filtered = feedbacks("candidateId" to "${cluster.id}")["content"].toList()
            filtered.map { it["feedbackId"].asLong() } shouldContainExactly listOf(latest, sameTime, old)
            with(filtered.first()) {
                propertyNames() shouldContainExactlyInAnyOrder
                    listOf("feedbackId", "candidateId", "productName", "content", "investigatorName", "createdAt")
                get("candidateId").asLong() shouldBe cluster.id
                get("productName").asString() shouldBe "루미에 앰플 세럼"
                get("content").asString() shouldBe "셋째 의견"
                get("investigatorName").asString() shouldBe "한도윤"
                get("createdAt").asString() shouldBe RECEIVED.plusSeconds(2).toString()
            }
        }

        @Test
        fun `후보의 피드백을 페이지로 나누고 없는 후보는 빈 목록이다`() {
            val cluster = forwarded()
            repeat(4) { feedback(cluster, "의견 $it", RECEIVED.plusSeconds(it.toLong())) }

            val page = feedbacks("candidateId" to "${cluster.id}", "size" to "3")
            page["content"].size() shouldBe 3
            page["totalElements"].asLong() shouldBe 4
            page["hasNext"].asBoolean() shouldBe true
            feedbacks("candidateId" to "${Long.MAX_VALUE}")["content"].size() shouldBe 0
        }

        @Test
        fun `목록 조건이 올바르지 않으면 400과 필드를 알려준다`() {
            listOf(
                "candidateId" to "abc",
                "page" to "-1",
                "page" to "1000001",
                "size" to "0",
                "size" to "101",
            ).forEach { (name, value) ->
                val (status, body) = request(get(ADMIN_PATH).param(name, value), fixture.admin)
                status shouldBe 400
                body["errors"][0]["field"].asString() shouldBe name
            }
        }

        @Test
        fun `등록은 조사관만, 목록은 관리자만 할 수 있다`() {
            val id = forwarded().id
            request(post(sendPath(id)).json(content("의견")), fixture.admin).first shouldBe 403
            request(post(sendPath(id)).json(content("의견")), null).first shouldBe 401
            request(get(ADMIN_PATH), fixture.investigator).first shouldBe 403
            request(get(ADMIN_PATH), null).first shouldBe 401
        }

        @Test
        fun `API 문서에 201과 오류 응답과 필수 필드가 나온다`() {
            val doc = mockMvc.call(mapper, get("/v3/api-docs")).second
            val create = doc["paths"]["/api/candidates/{candidateId}/feedbacks"]["post"]

            create["responses"].propertyNames() shouldContainExactlyInAnyOrder
                listOf("201", "400", "401", "403", "404")
            create["parameters"].toList().map { it["name"].asString() } shouldContainExactly listOf("candidateId")
            val schemas = doc["components"]["schemas"]
            schemas["FeedbackCreateRequest"]["required"].toList().map { it.asString() } shouldContainExactly
                listOf("content")
            schemas["FeedbackResponse"]["required"].toList().map { it.asString() } shouldContainAll
                listOf("feedbackId", "investigatorName")
        }

        private fun forwarded(): SuspectCluster {
            val cluster = fixture.cluster()
            val review = fixture.reviewed(cluster, CandidateReviewStatus.FORWARD)
            fixture.persist(
                CandidateInvestigation(fixture.investigator.id, review.id, result = InvestigationResult.SUSPECTED),
            )
            return cluster
        }

        // 생성 시각은 Auditing이 채우므로 정렬을 확인할 때는 저장한 뒤 바꾼다.
        private fun feedback(
            cluster: SuspectCluster,
            content: String,
            createdAt: Instant,
        ): Long {
            val feedback = fixture.persist(CandidateFeedback(fixture.investigator.id, cluster.id, content))
            entityManager.flush()
            entityManager
                .createQuery("update CandidateFeedback f set f.createdAt = :createdAt where f.id = :id")
                .setParameter("createdAt", createdAt)
                .setParameter("id", feedback.id)
                .executeUpdate()
            return feedback.id
        }

        private fun send(
            candidateId: Long,
            content: String,
        ) = request(post(sendPath(candidateId)).json(content(content)), fixture.investigator)

        private fun feedbacks(vararg params: Pair<String, String>): JsonNode {
            val builder = get(ADMIN_PATH)
            params.forEach { (name, value) -> builder.param(name, value) }
            val (status, body) = request(builder, fixture.admin)
            status shouldBe 200
            return body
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

        private fun MockHttpServletRequestBuilder.json(body: String): MockHttpServletRequestBuilder {
            contentType(MediaType.APPLICATION_JSON)
            return content(body)
        }

        private fun content(value: String): String = mapper.writeValueAsString(mapOf("content" to value))

        private fun sendPath(candidateId: Long) = "/api/candidates/$candidateId/feedbacks"

        private companion object {
            const val ADMIN_PATH = "/api/admin/feedbacks"
            val RECEIVED: Instant = Instant.parse("2026-11-06T00:20:00Z")
        }
    }
