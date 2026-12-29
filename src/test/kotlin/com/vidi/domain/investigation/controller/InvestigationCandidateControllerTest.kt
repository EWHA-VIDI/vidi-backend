package com.vidi.domain.investigation.controller

import com.vidi.domain.analysis.entity.AnalysisRun
import com.vidi.domain.analysis.entity.ClusterMember
import com.vidi.domain.analysis.entity.ClusterSignal
import com.vidi.domain.analysis.entity.SignalType
import com.vidi.domain.analysis.entity.SuspectCluster
import com.vidi.domain.investigation.entity.CandidateInvestigation
import com.vidi.domain.investigation.entity.InvestigationResult
import com.vidi.domain.member.entity.Member
import com.vidi.domain.member.entity.MemberRole
import com.vidi.domain.product.entity.Category
import com.vidi.domain.product.entity.Product
import com.vidi.domain.product.entity.Topic
import com.vidi.domain.review.entity.CandidateReview
import com.vidi.domain.review.entity.CandidateReviewStatus
import com.vidi.domain.youtube.entity.Comment
import com.vidi.domain.youtube.entity.Video
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotContain
import jakarta.persistence.EntityManager
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.http.MediaType
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.context.SecurityContextImpl
import org.springframework.security.web.context.RequestAttributeSecurityContextRepository
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put
import org.springframework.transaction.annotation.Transactional
import tools.jackson.databind.JsonNode
import tools.jackson.databind.ObjectMapper
import java.math.BigDecimal
import java.time.Duration
import java.time.Instant

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("local")
@Transactional
class InvestigationCandidateControllerTest
    @Autowired
    constructor(
        private val mockMvc: MockMvc,
        private val mapper: ObjectMapper,
        private val entityManager: EntityManager,
    ) {
        private lateinit var admin: Member
        private lateinit var investigatorA: Member
        private lateinit var investigatorB: Member
        private lateinit var topic: Topic
        private lateinit var product: Product
        private lateinit var run: AnalysisRun

        @BeforeEach
        fun setUp() {
            admin = persist(member("admin-test", "서지안", MemberRole.ADMIN))
            investigatorA = persist(member("investigator-a", "김조사", MemberRole.INVESTIGATOR))
            investigatorB = persist(member("investigator-b", "이조사", MemberRole.INVESTIGATOR))
            val category = persist(Category("스킨케어"))
            topic = persist(Topic(category, "여드름", "여드름,트러블"))
            product = persist(Product(category, "루미에 앰플 세럼"))
            run = persist(AnalysisRun(topicId = topic.id, startedAt = UPLOADED))
        }

        @Test
        fun `목록은 전달된 후보만 전달일 최신순으로 보여주고 조사 여부는 본인 기준이다`() {
            val older = cluster()
            val newer = cluster()
            val pending = cluster()
            val excluded = cluster()
            val olderReview = review(older, CandidateReviewStatus.FORWARD, FORWARDED)
            review(newer, CandidateReviewStatus.FORWARD, FORWARDED.plus(Duration.ofHours(1)))
            persist(CandidateReview(clusterId = pending.id))
            review(excluded, CandidateReviewStatus.EXCLUDE, FORWARDED)
            persist(CandidateInvestigation(investigatorA.id, olderReview.id, result = InvestigationResult.HOLD))
            val created = setOf(older.id, newer.id, pending.id, excluded.id)

            val forA = candidates(investigatorA, created)
            forA.map { it["candidateId"].asLong() } shouldContainExactly listOf(newer.id, older.id)
            forA.map { it["investigated"].asBoolean() } shouldContainExactly listOf(false, true)
            forA[1]["productName"].asString() shouldBe "루미에 앰플 세럼"
            forA[1]["score"].asInt() shouldBe 92
            // UTC 11-04 15:30은 한국 시간으로 11-05다.
            forA[1]["forwardedAt"].asString() shouldBe "2026-11-05"

            candidates(investigatorB, created).map { it["investigated"].asBoolean() } shouldContainExactly
                listOf(false, false)
            ids(investigatorA, created, "DONE") shouldContainExactly listOf(older.id)
            ids(investigatorA, created, "IN_PROGRESS") shouldContainExactly listOf(newer.id)
            ids(investigatorB, created, "DONE") shouldContainExactly emptyList()
        }

        @Test
        fun `목록은 페이지 정보를 감싸지 않고 내려준다`() {
            repeat(2) { review(cluster(), CandidateReviewStatus.FORWARD, FORWARDED) }

            val body = body(BASE_PATH, investigatorA, "size" to "1")

            body["content"].size() shouldBe 1
            body["page"].asInt() shouldBe 0
            body["size"].asInt() shouldBe 1
            body["hasNext"].asBoolean() shouldBe true
            body.has("data") shouldBe false
        }

        @Test
        fun `피드백만 남기고 결과를 저장하지 않은 후보는 진행 중이다`() {
            val cluster = cluster()
            val review = review(cluster, CandidateReviewStatus.FORWARD, FORWARDED)
            persist(CandidateInvestigation(investigatorA.id, review.id, feedback = "시간 신호 재확인 요청"))

            ids(investigatorA, setOf(cluster.id), "IN_PROGRESS") shouldContainExactly listOf(cluster.id)
            val detail = body("$BASE_PATH/${cluster.id}", investigatorA)
            detail["investigation"].isNull shouldBe true
            detail.toString() shouldNotContain "시간 신호 재확인 요청"
        }

        @Test
        fun `상세는 관리자 메모와 신호별 점수와 근거와 그래프를 보여준다`() {
            val cluster = cluster()
            val sibling = cluster()
            val hiddenSibling = cluster()
            review(cluster, CandidateReviewStatus.FORWARD, FORWARDED, "계정 반복 패턴이 뚜렷함")
            review(sibling, CandidateReviewStatus.FORWARD, FORWARDED)
            review(hiddenSibling, CandidateReviewStatus.EXCLUDE, FORWARDED)
            signal(cluster, SignalType.CROSS_VIDEO, "0.8100")
            signal(cluster, SignalType.TEXT_SIMILARITY, "0.8400")
            // 영상 7개: 첫 영상만 계정 2개, 나머지는 계정 A 하나씩
            val videos = (1..7).map { video("video-$it") }
            comment(cluster, videos[0], "b", Duration.ofMinutes(31))
            videos.forEach { comment(cluster, it, "a", Duration.ofMinutes(30)) }
            comment(cluster, videos[1], null, Duration.ofHours(5))

            val detail = body("$BASE_PATH/${cluster.id}", investigatorA)

            detail["adminMemo"].asString() shouldBe "계정 반복 패턴이 뚜렷함"
            detail["forwardedBy"].asString() shouldBe "서지안"
            detail["forwardedAt"].asString() shouldBe FORWARDED.toString()
            detail["score"].asInt() shouldBe 92
            val siblings = detail["sameProductClusters"].toList()
            siblings.map { it["candidateId"].asLong() } shouldContainExactly listOf(sibling.id)
            val signals = detail["signals"]
            signals["account"]["score"].asInt() shouldBe 81
            signals["account"]["evidences"].toList().map { it.asString() } shouldContainExactly
                listOf("같은 계정 1개가 영상 7개에 반복 등장")
            signals["sentence"]["evidences"].toList().map { it.asString() } shouldContainExactly listOf("구조가 닮은 댓글 9건")
            signals["time"]["score"].isNull shouldBe true
            signals["time"]["evidences"].toList().map { it.asString() } shouldContainExactly
                listOf("업로드 후 30분 내 제품 언급 7건")
            val graph = detail["graph"]
            graph["videos"].size() shouldBe 6
            graph["videos"][0]["label"].asString() shouldBe "V1"
            graph["videos"][0]["videoId"].asString() shouldBe "video-1"
            graph["videos"][0]["accountCount"].asInt() shouldBe 2
            graph["moreVideoCount"].asInt() shouldBe 1
            detail["investigation"].isNull shouldBe true
            detail.toString() shouldNotContain "ch_"
        }

        @Test
        fun `상세의 조사 결과는 본인 것만 보인다`() {
            val cluster = cluster()
            val review = review(cluster, CandidateReviewStatus.FORWARD, FORWARDED)
            persist(
                CandidateInvestigation(
                    investigatorB.id,
                    review.id,
                    result = InvestigationResult.SUSPECTED,
                    reason = "같은 문장 틀이 반복됨",
                ),
            )

            body("$BASE_PATH/${cluster.id}", investigatorA)["investigation"].isNull shouldBe true
            val investigation = body("$BASE_PATH/${cluster.id}", investigatorB)["investigation"]
            investigation["result"].asString() shouldBe "SUSPECTED"
            investigation["reason"].asString() shouldBe "같은 문장 틀이 반복됨"
        }

        @Test
        fun `전달되지 않은 후보와 없는 후보의 상세는 똑같이 404다`() {
            val pending = cluster()
            val excluded = cluster()
            persist(CandidateReview(clusterId = pending.id))
            review(excluded, CandidateReviewStatus.EXCLUDE, FORWARDED)

            listOf(pending.id, excluded.id, Long.MAX_VALUE).forEach { id ->
                val (status, body) = request("$BASE_PATH/$id", investigatorA)
                status shouldBe 404
                body["code"].asString() shouldBe "NOT_FOUND"
            }
        }

        @Test
        fun `관리자는 403이고 토큰이 없으면 401이다`() {
            request(BASE_PATH, admin).first shouldBe 403
            request("$BASE_PATH/1", admin).first shouldBe 403
            request(BASE_PATH, null).first shouldBe 401
        }

        @Test
        fun `페이지와 상태 값이 올바르지 않으면 400과 필드를 알려준다`() {
            listOf("size" to "101", "size" to "0", "page" to "-1", "status" to "CLOSED").forEach { param ->
                val (status, body) = request(BASE_PATH, investigatorA, param)
                status shouldBe 400
                body["code"].asString() shouldBe "INVALID_INPUT"
                body["errors"][0]["field"].asString() shouldBe param.first
            }
        }

        @Test
        fun `조사 결과를 저장하면 완료가 되고 수정해도 한 건만 남아 완료를 유지한다`() {
            val cluster = cluster()
            val review = review(cluster, CandidateReviewStatus.FORWARD, FORWARDED)

            val saved = save(cluster.id, investigatorA, SAVE_BODY)
            saved.first shouldBe 200
            saved.second["candidateId"].asLong() shouldBe cluster.id
            saved.second["result"].asString() shouldBe "SUSPECTED"
            saved.second["reason"].asString() shouldBe "같은 문장 틀이 반복됨"
            ids(investigatorA, setOf(cluster.id), "DONE") shouldContainExactly listOf(cluster.id)

            val updated = save(cluster.id, investigatorA, """{"result":"HOLD","reason":"추가 확인 필요"}""")
            updated.first shouldBe 200
            ids(investigatorA, setOf(cluster.id), "DONE") shouldContainExactly listOf(cluster.id)
            val investigation = body("$BASE_PATH/${cluster.id}", investigatorA)["investigation"]
            investigation["result"].asString() shouldBe "HOLD"
            investigation["reason"].asString() shouldBe "추가 확인 필요"
            investigation["savedAt"].asString() shouldBe updated.second["savedAt"].asString()
            investigations(review).size shouldBe 1
        }

        @Test
        fun `조사 결과는 조사관마다 따로 저장된다`() {
            val cluster = cluster()
            review(cluster, CandidateReviewStatus.FORWARD, FORWARDED)
            save(cluster.id, investigatorA, SAVE_BODY)

            body("$BASE_PATH/${cluster.id}", investigatorB)["investigation"].isNull shouldBe true
            ids(investigatorB, setOf(cluster.id), "IN_PROGRESS") shouldContainExactly listOf(cluster.id)

            save(cluster.id, investigatorB, """{"result":"NOT_AD","reason":"일반 후기로 보임"}""")
            val ofA = body("$BASE_PATH/${cluster.id}", investigatorA)["investigation"]
            ofA["result"].asString() shouldBe "SUSPECTED"
        }

        @Test
        fun `결과를 저장해도 먼저 남긴 피드백은 그대로다`() {
            val cluster = cluster()
            val review = review(cluster, CandidateReviewStatus.FORWARD, FORWARDED)
            persist(CandidateInvestigation(investigatorA.id, review.id, feedback = "시간 신호 재확인 요청"))

            save(cluster.id, investigatorA, SAVE_BODY).first shouldBe 200

            val investigation = investigations(review).single()
            investigation.feedback shouldBe "시간 신호 재확인 요청"
            investigation.result shouldBe InvestigationResult.SUSPECTED
        }

        @Test
        fun `판단 결과나 근거가 올바르지 않으면 400이고 저장하지 않는다`() {
            val cluster = cluster()
            val review = review(cluster, CandidateReviewStatus.FORWARD, FORWARDED)

            listOf(
                """{"reason":"근거"}""" to "result",
                """{"result":"HOLD"}""" to "reason",
                """{"result":"HOLD","reason":"  "}""" to "reason",
                """{"result":"HOLD","reason":"${"가".repeat(1001)}"}""" to "reason",
            ).forEach { (content, field) ->
                val (status, body) = save(cluster.id, investigatorA, content)
                status shouldBe 400
                body["code"].asString() shouldBe "INVALID_INPUT"
                body["errors"].toList().map { it["field"].asString() } shouldContainExactly listOf(field)
            }
            save(cluster.id, investigatorA, """{"result":"GUILTY","reason":"근거"}""").first shouldBe 400
            investigations(review).size shouldBe 0
            save(cluster.id, investigatorA, """{"result":"HOLD","reason":"${"가".repeat(1000)}"}""").first shouldBe 200
        }

        @Test
        fun `전달되지 않은 후보에는 저장할 수 없고 관리자는 403 토큰이 없으면 401이다`() {
            val pending = cluster()
            val forwarded = cluster()
            persist(CandidateReview(clusterId = pending.id))
            val review = review(forwarded, CandidateReviewStatus.FORWARD, FORWARDED)

            save(pending.id, investigatorA, SAVE_BODY).first shouldBe 404
            save(Long.MAX_VALUE, investigatorA, SAVE_BODY).first shouldBe 404
            save(forwarded.id, admin, SAVE_BODY).first shouldBe 403
            save(forwarded.id, null, SAVE_BODY).first shouldBe 401
            investigations(review).size shouldBe 0
        }

        private fun investigations(review: CandidateReview): List<CandidateInvestigation> =
            entityManager
                .createQuery(
                    "select i from CandidateInvestigation i where i.reviewId = :reviewId",
                    CandidateInvestigation::class.java,
                ).setParameter("reviewId", review.id)
                .resultList

        private fun save(
            candidateId: Long,
            member: Member?,
            content: String,
        ): Pair<Int, JsonNode> =
            perform(
                put("$BASE_PATH/$candidateId/investigation").contentType(MediaType.APPLICATION_JSON).content(content),
                member,
            )

        private fun ids(
            member: Member,
            created: Set<Long>,
            status: String,
        ) = candidates(member, created, status).map { it["candidateId"].asLong() }

        // 전달된 후보는 모두에게 보이므로 로컬 DB에 남은 데이터는 빼고 테스트가 만든 후보만 본다.
        private fun candidates(
            member: Member,
            created: Set<Long>,
            status: String? = null,
        ): List<JsonNode> {
            val params = listOfNotNull("size" to "100", status?.let { "status" to it })
            return body(BASE_PATH, member, *params.toTypedArray())["content"]
                .toList()
                .filter { it["candidateId"].asLong() in created }
        }

        private fun body(
            path: String,
            member: Member,
            vararg params: Pair<String, String>,
        ): JsonNode {
            val (status, body) = request(path, member, *params)
            status shouldBe 200
            return body
        }

        private fun request(
            path: String,
            member: Member?,
            vararg params: Pair<String, String>,
        ): Pair<Int, JsonNode> {
            val builder = get(path)
            params.forEach { (name, value) -> builder.param(name, value) }
            return perform(builder, member)
        }

        private fun perform(
            builder: MockHttpServletRequestBuilder,
            member: Member?,
        ): Pair<Int, JsonNode> {
            entityManager.flush()
            entityManager.clear()
            if (member != null) {
                val authorities = listOf(SimpleGrantedAuthority("ROLE_${member.role}"))
                val token =
                    UsernamePasswordAuthenticationToken.authenticated(member.id.toString(), null, authorities)
                // 로그인 없이 권한별 응답만 확인하려고 무상태 필터 체인이 읽는 요청 속성에 인증을 넣는다.
                builder.requestAttr(
                    RequestAttributeSecurityContextRepository.DEFAULT_REQUEST_ATTR_NAME,
                    SecurityContextImpl(token),
                )
            }
            val response = mockMvc.perform(builder).andReturn().response
            return response.status to mapper.readTree(response.contentAsByteArray)
        }

        private fun <T : Any> persist(entity: T): T = entity.also(entityManager::persist)

        private fun member(
            loginId: String,
            name: String,
            role: MemberRole,
        ) = Member(loginId, "{bcrypt}hash", name, "$loginId@example.com", "테스트 기관", role)

        private fun cluster() = persist(SuspectCluster(run, product.id, BigDecimal("0.9200"), 3, 5, 2))

        private fun review(
            cluster: SuspectCluster,
            status: CandidateReviewStatus,
            processedAt: Instant,
            reason: String = "검토 의견",
        ) = persist(CandidateReview(cluster.id, admin.id, reason, status, processedAt))

        private fun signal(
            cluster: SuspectCluster,
            type: SignalType,
            value: String,
        ) = persist(ClusterSignal(cluster, type, BigDecimal(value)))

        private fun video(id: String) =
            persist(
                Video(
                    videoId = id,
                    topicId = topic.id,
                    uploaderChannelId = "ch_uploader",
                    title = "[합성] $id",
                    publishedAt = UPLOADED,
                    collectedAt = UPLOADED,
                ),
            )

        private fun comment(
            cluster: SuspectCluster,
            video: Video,
            author: String?,
            afterUpload: Duration,
        ) {
            val id = "cm_${video.videoId}_$author"
            persist(
                Comment(
                    commentId = id,
                    video = video,
                    authorChannelId = author?.let { "ch_$it" },
                    content = "이거 쓰고 진정됐어요",
                    publishedAt = UPLOADED.plus(afterUpload),
                    collectedAt = UPLOADED,
                ),
            )
            persist(ClusterMember(cluster, id))
        }

        private companion object {
            const val BASE_PATH = "/api/investigator/candidates"
            const val SAVE_BODY = """{"result":"SUSPECTED","reason":"같은 문장 틀이 반복됨"}"""
            val UPLOADED: Instant = Instant.parse("2026-11-01T00:00:00Z")
            val FORWARDED: Instant = Instant.parse("2026-11-04T15:30:00Z")
        }
    }
