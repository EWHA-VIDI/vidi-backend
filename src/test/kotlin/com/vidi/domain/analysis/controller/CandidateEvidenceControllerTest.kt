package com.vidi.domain.analysis.controller

import com.vidi.domain.analysis.entity.AnalysisRun
import com.vidi.domain.analysis.entity.AnalysisRunStatus
import com.vidi.domain.analysis.entity.ClusterMember
import com.vidi.domain.analysis.entity.ExtractionMethod
import com.vidi.domain.analysis.entity.ProductMention
import com.vidi.domain.analysis.entity.SuspectCluster
import com.vidi.domain.member.entity.Member
import com.vidi.domain.member.entity.MemberRole
import com.vidi.domain.product.entity.Category
import com.vidi.domain.product.entity.Product
import com.vidi.domain.product.entity.Topic
import com.vidi.domain.review.entity.CandidateReview
import com.vidi.domain.review.entity.CandidateReviewStatus
import com.vidi.domain.youtube.entity.ChannelAccount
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
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.context.SecurityContextImpl
import org.springframework.security.web.context.RequestAttributeSecurityContextRepository
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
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
class CandidateEvidenceControllerTest
    @Autowired
    constructor(
        private val mockMvc: MockMvc,
        private val mapper: ObjectMapper,
        private val entityManager: EntityManager,
    ) {
        private lateinit var admin: Member
        private lateinit var investigator: Member
        private lateinit var topic: Topic
        private lateinit var product: Product
        private lateinit var videoOne: Video
        private lateinit var videoTwo: Video

        @BeforeEach
        fun setUp() {
            admin = persist(member("evidence-admin", "서지안", MemberRole.ADMIN))
            investigator = persist(member("evidence-investigator", "김조사", MemberRole.INVESTIGATOR))
            val category = persist(Category("스킨케어"))
            topic = persist(Topic(category, "여드름", "여드름,트러블"))
            product = persist(Product(category, "루미에 앰플 세럼"))
            videoOne = video("video-1")
            videoTwo = video("video-2")
        }

        @Test
        fun `댓글은 경과 시간 순서로 라벨과 공통 표현 위치를 보여주고 채널 ID는 넣지 않는다`() {
            val id = forwarded()
            // 계정 수가 많은 영상 2가 V1이 된다.
            comment(id, videoTwo, "b", Duration.ofHours(3), "이거 쓰고 진정됐어요")
            comment(id, videoTwo, "a", Duration.ofMinutes(27), "저도 이거 쓰고 진정됐어요")
            comment(id, videoOne, "a", Duration.ofHours(30), "좋아요")
            comment(id, videoOne, null, Duration.ofMinutes(-5), "기대됩니다")

            val body = body(id, "comments", investigator)

            body["candidateId"].asLong() shouldBe id
            body["productName"].asString() shouldBe "루미에 앰플 세럼"
            body["viewerName"].asString() shouldBe "김조사"
            val content = body["content"].toList()
            content.map { it["minutesAfterUpload"].asLong() } shouldContainExactly listOf(0L, 27L, 180L, 1800L)
            content.map { it["videoLabel"].asString() } shouldContainExactly listOf("V2", "V1", "V1", "V2")
            content[0]["accountLabel"].isNull shouldBe true
            content.drop(1).map { it["accountLabel"].asString() } shouldContainExactly listOf("계정 A", "계정 B", "계정 A")
            content[1]["similarity"].isNull shouldBe true
            content[1]["commonExpressions"].size() shouldBe 1
            content[1]["commonExpressions"][0]["start"].asInt() shouldBe 3
            content[1]["commonExpressions"][0]["end"].asInt() shouldBe 14
            content[3]["commonExpressions"].size() shouldBe 0
            body.has("totalElements") shouldBe false
            body.toString() shouldNotContain "ch_"
        }

        @Test
        fun `페이지를 넘겨도 계정 라벨이 같고 마지막 페이지를 알려준다`() {
            val id = forwarded()
            listOf("a", "b", "a").forEachIndexed { index, author ->
                comment(id, videoOne, author, Duration.ofMinutes(index.toLong()), "댓글 $index")
            }

            val first = body(id, "comments", investigator, "size" to "2")
            val second = body(id, "comments", investigator, "size" to "2", "page" to "1")
            val beyond = body(id, "comments", investigator, "size" to "100", "page" to "${Int.MAX_VALUE}")

            first["hasNext"].asBoolean() shouldBe true
            second["hasNext"].asBoolean() shouldBe false
            second["page"].asInt() shouldBe 1
            second["content"].toList().map { it["accountLabel"].asString() } shouldContainExactly listOf("계정 A")
            beyond["content"].size() shouldBe 0
            beyond["hasNext"].asBoolean() shouldBe false
        }

        @Test
        fun `시간은 구간별 댓글 수와 군집 밖 같은 제품 댓글의 기준선을 보여준다`() {
            val id = forwarded()
            comment(id, videoOne, "a", Duration.ofMinutes(10))
            comment(id, videoTwo, "b", Duration.ofMinutes(59))
            comment(id, videoOne, "c", Duration.ofHours(6))
            val late = comment(id, videoOne, "d", Duration.ofHours(50))
            // 군집 댓글과 대표 제품이 아닌 언급은 기준선에서 빠지고, 추출 방식이 둘이어도 댓글 하나로 센다.
            mention(late)
            val ordinary = comment(null, videoOne, "e", Duration.ofHours(6))
            mention(ordinary)
            mention(ordinary, ExtractionMethod.COQE)
            mention(comment(null, videoOne, "f", Duration.ofHours(7)))
            mention(comment(null, videoTwo, "g", Duration.ofHours(8)))
            mention(comment(null, videoTwo, "h", Duration.ofHours(1)), primary = false)

            val body = body(id, "timeline", investigator)

            body["bucketHours"].asInt() shouldBe 1
            body["buckets"].toList().map { it["fromHour"].asInt() to it["commentCount"].asInt() } shouldContainExactly
                listOf(0 to 2, 6 to 1, 50 to 1)
            body["earlyWindowHours"].asInt() shouldBe 6
            body["earlyShare"].asDouble() shouldBe 0.75
            body["baselineEarlyShare"].asDouble() shouldBe 0.33
            body["viewerName"].asString() shouldBe "김조사"
        }

        @Test
        fun `비교할 일반 댓글이 없으면 기준선은 null이다`() {
            val id = forwarded()
            comment(id, videoOne, "a", Duration.ofMinutes(10))

            body(id, "timeline", investigator)["baselineEarlyShare"].isNull shouldBe true
        }

        @Test
        fun `계정은 댓글 수 순서로 댓글 탭과 같은 라벨과 활동 영상 수를 보여준다`() {
            val id = forwarded()
            persist(ChannelAccount("ch_b", "채널 이름", UPLOADED.minus(Duration.ofDays(41)), collectedAt = UPLOADED))
            comment(id, videoOne, "a", Duration.ofMinutes(1))
            comment(id, videoOne, "b", Duration.ofMinutes(2))
            comment(id, videoTwo, "b", Duration.ofDays(3))
            comment(id, videoTwo, null, Duration.ofDays(3))

            val body = body(id, "accounts", investigator)

            val content = body["content"].toList()
            content.map { it["accountLabel"].asString() } shouldContainExactly listOf("계정 B", "계정 A")
            content.map { it["commentCount"].asInt() } shouldContainExactly listOf(2, 1)
            content.map { it["videoCount"].asInt() } shouldContainExactly listOf(2, 1)
            content[0]["accountAgeDays"].asInt() shouldBe 41
            content[1]["accountAgeDays"].isNull shouldBe true
            body["hasNext"].asBoolean() shouldBe false
            body.toString() shouldNotContain "ch_"
            body.toString() shouldNotContain "채널 이름"
        }

        @Test
        fun `계정이 26개를 넘으면 라벨이 AA로 이어진다`() {
            val id = forwarded()
            repeat(28) { comment(id, videoOne, "$it", Duration.ofMinutes(it.toLong())) }

            val labels = body(id, "accounts", investigator)["content"].toList().map { it["accountLabel"].asString() }

            labels.slice(24..27) shouldContainExactly listOf("계정 Y", "계정 Z", "계정 AA", "계정 AB")
        }

        @Test
        fun `관련 법령은 댓글 수가 많은 유형부터 표현과 조항을 보여준다`() {
            val id = forwarded()
            comment(id, videoOne, "a", Duration.ofMinutes(1), "내돈내산 후기예요")
            val first = comment(id, videoOne, "b", Duration.ofMinutes(2), "이거 쓰고 트러블이 싹 치료됐어요!")
            comment(id, videoOne, "c", Duration.ofMinutes(3), "저도 트러블이 싹 치료됐어요")
            val other = comment(id, videoTwo, "d", Duration.ofMinutes(4), "여드름이 없어졌어요")
            comment(id, videoTwo, "e", Duration.ofMinutes(5), "피부과 치료 중이라 못 써요")

            val body = body(id, "laws", investigator)

            val matches = body["matches"].toList()
            matches.map { it["type"].asString() to it["count"].asInt() } shouldContainExactly
                listOf("의약품 오인 표현" to 3, "직접 구매 주장" to 1)
            matches[0]["law"]["name"].asString() shouldBe "화장품법"
            matches[0]["law"]["article"].asString() shouldBe "제13조 제1항 제1호"
            matches[1]["law"]["article"].asString() shouldBe "제3조 제1항 제2호"
            val expressions = matches[0]["expressions"].toList()
            expressions.map { it["text"].asString() to it["commentId"].asString() } shouldContainExactly
                listOf("트러블이 싹 치료됐어요" to first, "여드름이 없어졌어요" to other)
            body["commonLaws"].toList().map { it["title"].asString() to it["name"].asString() } shouldContainExactly
                listOf(
                    "부당한 표시ㆍ광고 금지" to "표시ㆍ광고의 공정화에 관한 법률",
                    "경제적 이해관계 공개" to "추천ㆍ보증 등에 관한 표시ㆍ광고 심사지침",
                )

            val comments = body(id, "comments", investigator)["content"].toList()
            comments.map { comment ->
                val text = comment["text"].asString()
                comment["lawExpressions"].toList().map {
                    text.substring(it["start"].asInt(), it["end"].asInt()) to it["type"].asString()
                }
            } shouldContainExactly
                listOf(
                    listOf("내돈내산" to "직접 구매 주장"),
                    listOf("트러블이 싹 치료됐어요" to "의약품 오인 표현"),
                    listOf("트러블이 싹 치료됐어요" to "의약품 오인 표현"),
                    listOf("여드름이 없어졌어요" to "의약품 오인 표현"),
                    emptyList(),
                )
        }

        @Test
        fun `실제 표현은 5개까지만 보여주고 일치한 표현이 없으면 공통 법령만 보여준다`() {
            val many = forwarded()
            (1L..6L).forEach { comment(many, videoOne, "$it", Duration.ofMinutes(it), "여드름이 ${it}일 만에 사라졌어요") }
            val none = forwarded()
            comment(none, videoTwo, "a", Duration.ofMinutes(1), "촉촉해서 좋아요")

            val match = body(many, "laws", investigator)["matches"][0]
            match["count"].asInt() shouldBe 6
            match["expressions"].size() shouldBe 5
            val body = body(none, "laws", investigator)
            body["matches"].size() shouldBe 0
            body["commonLaws"].size() shouldBe 2
        }

        @Test
        fun `조사관은 전달된 후보만 보고 관리자는 적재가 끝난 후보를 모두 본다`() {
            val pending = cluster()
            persist(CandidateReview(clusterId = pending))
            val excluded = cluster()
            review(excluded, CandidateReviewStatus.EXCLUDE)
            val loading = cluster(AnalysisRunStatus.RUNNING)

            TABS.forEach { tab ->
                listOf(pending, excluded, loading, Long.MAX_VALUE).forEach { id ->
                    val (status, body) = request(id, tab, investigator)
                    status shouldBe 404
                    body["code"].asString() shouldBe "NOT_FOUND"
                }
                listOf(pending, excluded).forEach { request(it, tab, admin).first shouldBe 200 }
                listOf(loading, Long.MAX_VALUE).forEach { request(it, tab, admin).first shouldBe 404 }
                request(pending, tab, null).first shouldBe 401
            }
        }

        @Test
        fun `페이지 값이 올바르지 않으면 400과 필드를 알려준다`() {
            val id = forwarded()
            listOf("comments", "accounts").forEach { tab ->
                listOf("size" to "101", "size" to "0", "page" to "-1").forEach { param ->
                    val (status, body) = request(id, tab, investigator, param)
                    status shouldBe 400
                    body["code"].asString() shouldBe "INVALID_INPUT"
                    body["errors"][0]["field"].asString() shouldBe param.first
                }
            }
        }

        private fun body(
            candidateId: Long,
            tab: String,
            member: Member,
            vararg params: Pair<String, String>,
        ): JsonNode {
            val (status, body) = request(candidateId, tab, member, *params)
            status shouldBe 200
            return body
        }

        private fun request(
            candidateId: Long,
            tab: String,
            member: Member?,
            vararg params: Pair<String, String>,
        ): Pair<Int, JsonNode> {
            entityManager.flush()
            entityManager.clear()
            val builder = get("/api/candidates/$candidateId/evidence/$tab")
            params.forEach { (name, value) -> builder.param(name, value) }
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

        private fun forwarded(): Long = cluster().also { review(it, CandidateReviewStatus.FORWARD) }

        private fun cluster(status: AnalysisRunStatus = AnalysisRunStatus.DONE): Long {
            val run = persist(AnalysisRun(topicId = topic.id, status = status, startedAt = UPLOADED))
            return persist(SuspectCluster(run, product.id, BigDecimal("0.9200"), 3, 5, 2)).id
        }

        private fun review(
            clusterId: Long,
            status: CandidateReviewStatus,
        ) = persist(CandidateReview(clusterId, admin.id, "검토 의견", status, UPLOADED))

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
            clusterId: Long?,
            video: Video,
            author: String?,
            afterUpload: Duration,
            content: String = "이거 쓰고 진정됐어요",
        ): String {
            val id = "cm_${video.videoId}_${author}_${afterUpload.toMinutes()}"
            entityManager.persist(
                Comment(
                    commentId = id,
                    video = entityManager.getReference(Video::class.java, video.videoId),
                    authorChannelId = author?.let { "ch_$it" },
                    content = content,
                    publishedAt = UPLOADED.plus(afterUpload),
                    collectedAt = UPLOADED,
                ),
            )
            if (clusterId != null) {
                persist(ClusterMember(entityManager.getReference(SuspectCluster::class.java, clusterId), id))
            }
            return id
        }

        private fun mention(
            commentId: String,
            method: ExtractionMethod = ExtractionMethod.NER,
            primary: Boolean = true,
        ) = persist(ProductMention(commentId, product.id, method, primary))

        private companion object {
            val TABS = listOf("comments", "timeline", "accounts", "laws")
            val UPLOADED: Instant = Instant.parse("2026-11-01T00:00:00Z")
        }
    }
