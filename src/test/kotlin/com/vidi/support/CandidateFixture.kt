package com.vidi.support

import com.vidi.domain.analysis.entity.AnalysisRun
import com.vidi.domain.analysis.entity.AnalysisRunStatus
import com.vidi.domain.analysis.entity.SuspectCluster
import com.vidi.domain.member.entity.Member
import com.vidi.domain.member.entity.MemberRole
import com.vidi.domain.product.entity.Category
import com.vidi.domain.product.entity.Product
import com.vidi.domain.product.entity.Topic
import com.vidi.domain.review.entity.CandidateReview
import com.vidi.domain.review.entity.CandidateReviewStatus
import jakarta.persistence.EntityManager
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.context.SecurityContextImpl
import org.springframework.security.web.context.RequestAttributeSecurityContextRepository
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder
import tools.jackson.databind.JsonNode
import tools.jackson.databind.ObjectMapper
import java.math.BigDecimal
import java.time.Instant

/** 후보 API 테스트에 쓰는 회원, 후보, 검토 데이터. */
class CandidateFixture(
    private val entityManager: EntityManager,
) {
    val admin = persist(member("fixture-admin", "서지안", MemberRole.ADMIN))
    val investigator = persist(member("fixture-investigator", "한도윤", MemberRole.INVESTIGATOR))
    private val category = persist(Category("스킨케어"))
    val topic = persist(Topic(category, "여드름", "여드름,트러블"))
    val product = persist(Product(category, "루미에 앰플 세럼"))
    val otherProduct = persist(Product(category, "다른 제품"))

    fun cluster(
        score: String = "0.9200",
        finishedAt: Instant = FINISHED,
        status: AnalysisRunStatus = AnalysisRunStatus.DONE,
        product: Product = this.product,
    ): SuspectCluster {
        val run = AnalysisRun(topicId = topic.id, status = status, startedAt = finishedAt, finishedAt = finishedAt)
        return persist(SuspectCluster(persist(run), product.id, BigDecimal(score), 11, 37, 5))
    }

    fun pending(cluster: SuspectCluster): CandidateReview = persist(CandidateReview(cluster.id))

    fun reviewed(
        cluster: SuspectCluster,
        status: CandidateReviewStatus,
        processedAt: Instant = PROCESSED,
        reason: String = "계정 반복 패턴이 뚜렷함",
    ): CandidateReview = persist(CandidateReview(cluster.id, admin.id, reason, status, processedAt))

    fun <T : Any> persist(entity: T): T = entity.also(entityManager::persist)

    private fun member(
        loginId: String,
        name: String,
        role: MemberRole,
    ) = Member(loginId, "{bcrypt}hash", name, "$loginId@example.com", "테스트 기관", role)

    companion object {
        /** 한국 시간으로는 다음 날인 2026-11-05다. */
        val FINISHED: Instant = Instant.parse("2026-11-04T15:30:00Z")
        val PROCESSED: Instant = Instant.parse("2026-11-06T01:12:00Z")
    }
}

/** 로그인 없이 권한별 응답만 확인하려고 무상태 필터 체인이 읽는 요청 속성에 인증을 넣는다. */
fun MockHttpServletRequestBuilder.loginAs(member: Member): MockHttpServletRequestBuilder {
    val authorities = listOf(SimpleGrantedAuthority("ROLE_${member.role}"))
    val token = UsernamePasswordAuthenticationToken.authenticated(member.id.toString(), null, authorities)
    return requestAttr(
        RequestAttributeSecurityContextRepository.DEFAULT_REQUEST_ATTR_NAME,
        SecurityContextImpl(token),
    )
}

/** 상태 코드와 JSON 본문을 돌려준다. */
fun MockMvc.call(
    mapper: ObjectMapper,
    request: MockHttpServletRequestBuilder,
): Pair<Int, JsonNode> {
    val response = perform(request).andReturn().response
    return response.status to mapper.readTree(response.contentAsByteArray)
}
