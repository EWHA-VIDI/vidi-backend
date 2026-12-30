package com.vidi.domain.analysis.controller

import com.vidi.domain.analysis.entity.AnalysisRun
import com.vidi.domain.analysis.entity.AnalysisRunStatus
import com.vidi.domain.analysis.entity.EvidenceViewLog
import com.vidi.domain.analysis.entity.EvidenceViewType
import com.vidi.domain.analysis.entity.SuspectCluster
import com.vidi.domain.analysis.repository.EvidenceViewLogRepository
import com.vidi.domain.member.entity.Member
import com.vidi.domain.member.entity.MemberRole
import com.vidi.domain.product.entity.Category
import com.vidi.domain.product.entity.Product
import com.vidi.domain.product.entity.Topic
import com.vidi.domain.review.entity.CandidateReview
import com.vidi.domain.review.entity.CandidateReviewStatus
import com.vidi.support.MutableClock
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import jakarta.persistence.EntityManager
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Primary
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
import java.time.Instant

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("local")
@Transactional
class EvidenceViewLogControllerTest
    @Autowired
    constructor(
        private val mockMvc: MockMvc,
        private val mapper: ObjectMapper,
        private val entityManager: EntityManager,
        private val viewLogRepository: EvidenceViewLogRepository,
        private val clock: MutableClock,
    ) {
        @TestConfiguration
        class ClockTestConfig {
            @Bean
            @Primary
            fun mutableClock() = MutableClock(VIEWED)
        }

        private lateinit var admin: Member
        private lateinit var kim: Member
        private lateinit var lee: Member
        private lateinit var topic: Topic
        private lateinit var product: Product

        @BeforeEach
        fun setUp() {
            clock.now = VIEWED
            admin = persist(member("view-log-admin", "서지안", MemberRole.ADMIN))
            kim = persist(member("view-log-kim", "김조사", MemberRole.INVESTIGATOR))
            lee = persist(member("view-log-lee", "이조사", MemberRole.INVESTIGATOR))
            val category = persist(Category("스킨케어"))
            topic = persist(Topic(category, "여드름", "여드름,트러블"))
            product = persist(Product(category, "루미에 앰플 세럼"))
        }

        @Test
        fun `증거 탭을 열 때마다 열람자와 시각과 탭을 기록한다`() {
            val id = forwarded().id

            EVIDENCE_TABS.forEach { request("/api/candidates/$id/evidence/$it", kim).first shouldBe 200 }
            clock.now = VIEWED.plusSeconds(60)
            request("/api/candidates/$id/evidence/timeline", admin).first shouldBe 200

            val content = search("candidateId" to "$id")["content"].toList()
            content.map { it["view"].asString() } shouldContainExactly
                listOf("TIMELINE", "ACCOUNTS", "TIMELINE", "COMMENTS")
            content.map { it["viewerName"].asString() } shouldContainExactly
                listOf("서지안", "김조사", "김조사", "김조사")
            content[0]["viewedAt"].asString() shouldBe "2026-12-10T03:01:00Z"
            content[1]["viewedAt"].asString() shouldBe "2026-12-10T03:00:00Z"
            content[1]["viewerId"].asLong() shouldBe kim.id
            content[1]["candidateId"].asLong() shouldBe id
            content[1]["productName"].asString() shouldBe "루미에 앰플 세럼"
        }

        @Test
        fun `첫 페이지를 거치지 않고 다음 페이지로 바로 들어와도 한 번 기록한다`() {
            val id = forwarded().id
            val open = { member: Member, page: String ->
                listOf("comments", "accounts").forEach {
                    request("/api/candidates/$id/evidence/$it", member, "page" to page).first shouldBe 200
                }
            }
            val total = { search("candidateId" to "$id")["totalElements"].asLong() }

            open(kim, "1")
            total() shouldBe 2
            open(kim, "2")
            total() shouldBe 2
            // 다른 사람의 기록이나 오래된 기록으로 대신하지 않는다.
            open(lee, "1")
            total() shouldBe 4
            clock.now = VIEWED.plusSeconds(31 * 60)
            open(kim, "1")
            total() shouldBe 6
        }

        @Test
        fun `이어서 다음 페이지를 넘기거나 증거를 보지 못한 요청은 기록하지 않는다`() {
            val id = forwarded().id
            listOf("comments", "accounts").forEach { request("/api/candidates/$id/evidence/$it", kim) }
            val before = viewLogRepository.count()
            val hidden = cluster().id

            listOf("comments", "accounts").forEach {
                request("/api/candidates/$id/evidence/$it", kim, "page" to "1").first shouldBe 200
                request("/api/candidates/$id/evidence/$it", kim, "size" to "101").first shouldBe 400
            }
            EVIDENCE_TABS.forEach {
                request("/api/candidates/$hidden/evidence/$it", kim).first shouldBe 404
                request("/api/candidates/$id/evidence/$it", null).first shouldBe 401
            }

            viewLogRepository.count() shouldBe before
        }

        @Test
        fun `열람자 이름과 후보와 탭으로 거르고 조건을 모두 만족하는 기록만 보여준다`() {
            val first = forwarded()
            val second = forwarded()
            val kimFirst = log(kim, first, EvidenceViewType.COMMENTS)
            val kimSecond = log(kim, second, EvidenceViewType.ACCOUNTS)
            val leeFirst = log(lee, first, EvidenceViewType.ACCOUNTS)

            ids("candidateId" to "${first.id}") shouldContainExactly listOf(leeFirst, kimFirst)
            ids("viewerName" to " 김조 ") shouldContainExactly listOf(kimSecond, kimFirst)
            ids("viewerName" to "조사", "view" to "ACCOUNTS") shouldContainExactly listOf(leeFirst, kimSecond)
            ids("viewerName" to "김조사", "candidateId" to "${first.id}", "view" to "COMMENTS") shouldContainExactly
                listOf(kimFirst)
            ids("viewerName" to "없는 이름") shouldContainExactly emptyList()
            ids("viewerName" to "%") shouldContainExactly emptyList()
            ids("viewerName" to "", "candidateId" to "${second.id}") shouldContainExactly listOf(kimSecond)
        }

        @Test
        fun `날짜는 한국 시간으로 시작일과 종료일을 모두 포함한다`() {
            val cluster = forwarded()
            // 한국 시간 12월 9일 23시 59분 59초, 10일 0시, 10일 23시 59분 59초, 11일 0시
            val logs =
                listOf("2026-12-09T14:59:59Z", "2026-12-09T15:00:00Z", "2026-12-10T14:59:59Z", "2026-12-10T15:00:00Z")
                    .map { log(kim, cluster, EvidenceViewType.COMMENTS, Instant.parse(it)) }
            val candidate = "candidateId" to "${cluster.id}"

            ids(candidate, "from" to "2026-12-10", "to" to "2026-12-10") shouldContainExactly
                listOf(logs[2], logs[1])
            ids(candidate, "from" to "2026-12-10") shouldContainExactly listOf(logs[3], logs[2], logs[1])
            ids(candidate, "to" to "2026-12-09") shouldContainExactly listOf(logs[0])
        }

        @Test
        fun `최신순으로 페이지를 나누고 전체 건수를 알려준다`() {
            val cluster = forwarded()
            val logs = List(3) { log(kim, cluster, EvidenceViewType.COMMENTS) }
            val candidate = "candidateId" to "${cluster.id}"

            val first = search(candidate, "size" to "2")
            val second = search(candidate, "size" to "2", "page" to "1")

            first["content"].toList().map { it["viewLogId"].asLong() } shouldContainExactly listOf(logs[2], logs[1])
            first["totalElements"].asLong() shouldBe 3
            first["hasNext"].asBoolean() shouldBe true
            second["content"].toList().map { it["viewLogId"].asLong() } shouldContainExactly listOf(logs[0])
            second["hasNext"].asBoolean() shouldBe false
        }

        @Test
        fun `관리자만 열람 기록을 조회한다`() {
            request(VIEW_LOGS, kim).first shouldBe 403
            request(VIEW_LOGS, null).first shouldBe 401
        }

        @Test
        fun `검색 조건의 형식이 올바르지 않으면 400과 필드를 알려준다`() {
            listOf(
                "from" to "2026/12/10",
                "to" to "어제",
                "candidateId" to "abc",
                "view" to "LAWS",
                "page" to "-1",
                "size" to "101",
            ).forEach { param ->
                val (status, body) = request(VIEW_LOGS, admin, param)
                status shouldBe 400
                body["code"].asString() shouldBe "INVALID_INPUT"
                body["errors"][0]["field"].asString() shouldBe param.first
            }
        }

        private fun ids(vararg params: Pair<String, String>): List<Long> =
            search(*params)["content"].toList().map { it["viewLogId"].asLong() }

        private fun search(vararg params: Pair<String, String>): JsonNode {
            val (status, body) = request(VIEW_LOGS, admin, *params)
            status shouldBe 200
            return body
        }

        private fun request(
            url: String,
            member: Member?,
            vararg params: Pair<String, String>,
        ): Pair<Int, JsonNode> {
            entityManager.flush()
            entityManager.clear()
            val builder = get(url)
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

        private fun log(
            viewer: Member,
            cluster: SuspectCluster,
            view: EvidenceViewType,
            at: Instant = VIEWED,
        ): Long {
            clock.now = at
            val reference = entityManager.getReference(SuspectCluster::class.java, cluster.id)
            return viewLogRepository.saveAndFlush(EvidenceViewLog(viewer.id, reference, view)).id
        }

        private fun <T : Any> persist(entity: T): T = entity.also(entityManager::persist)

        private fun member(
            loginId: String,
            name: String,
            role: MemberRole,
        ) = Member(loginId, "{bcrypt}hash", name, "$loginId@example.com", "테스트 기관", role)

        private fun forwarded(): SuspectCluster =
            cluster().also {
                persist(CandidateReview(it.id, admin.id, "검토 의견", CandidateReviewStatus.FORWARD, VIEWED))
            }

        private fun cluster(): SuspectCluster {
            val run = persist(AnalysisRun(topicId = topic.id, status = AnalysisRunStatus.DONE, startedAt = VIEWED))
            return persist(SuspectCluster(run, product.id, BigDecimal("0.9200"), 3, 5, 2))
        }

        private companion object {
            const val VIEW_LOGS = "/api/admin/evidence-view-logs"
            val EVIDENCE_TABS = listOf("comments", "timeline", "accounts")
            val VIEWED: Instant = Instant.parse("2026-12-10T03:00:00Z")
        }
    }
