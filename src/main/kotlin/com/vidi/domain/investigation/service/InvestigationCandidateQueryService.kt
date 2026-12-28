package com.vidi.domain.investigation.service

import com.vidi.domain.analysis.dto.toDisplayScore
import com.vidi.domain.analysis.service.ClusterEvidenceQueryService
import com.vidi.domain.analysis.service.ClusterQueryService
import com.vidi.domain.investigation.dto.InvestigationCandidateDetailResponse
import com.vidi.domain.investigation.dto.InvestigationCandidateSummaryResponse
import com.vidi.domain.investigation.dto.MyInvestigationResponse
import com.vidi.domain.investigation.dto.SameProductClusterResponse
import com.vidi.domain.investigation.entity.InvestigationStatus
import com.vidi.domain.investigation.repository.CandidateInvestigationRepository
import com.vidi.domain.member.service.MemberQueryService
import com.vidi.domain.product.service.ProductQueryService
import com.vidi.domain.review.service.ReviewQueryService
import com.vidi.global.response.PageResponse
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.ZoneId

/** 조사관이 보는 조사 후보. 조사 상태와 결과는 조회한 조사관 본인 것만 넣는다. */
@Service
@Transactional(readOnly = true)
class InvestigationCandidateQueryService(
    private val candidateInvestigationRepository: CandidateInvestigationRepository,
    private val reviewQueryService: ReviewQueryService,
    private val clusterQueryService: ClusterQueryService,
    private val clusterEvidenceQueryService: ClusterEvidenceQueryService,
    private val productQueryService: ProductQueryService,
    private val memberQueryService: MemberQueryService,
) {
    fun getCandidates(
        investigatorId: Long,
        status: InvestigationStatus?,
        pageable: Pageable,
    ): PageResponse<InvestigationCandidateSummaryResponse> {
        val investigated = status?.let { it == InvestigationStatus.DONE }
        val candidates =
            candidateInvestigationRepository.findForwardedCandidates(investigatorId, investigated, pageable)
        val clusters = clusterQueryService.getClusters(candidates.content.map { it.clusterId })
        val productNames = productQueryService.getNames(clusters.values.map { it.productId })
        return PageResponse.from(candidates) { candidate ->
            val cluster = clusters.getValue(candidate.clusterId)
            InvestigationCandidateSummaryResponse(
                candidateId = cluster.id,
                productId = cluster.productId,
                productName = productNames.getValue(cluster.productId),
                score = cluster.suspicionScore.toDisplayScore(),
                forwardedAt =
                    checkNotNull(candidate.forwardedAt) { "전달된 후보에 처리 시각이 없다: ${cluster.id}" }
                        .atZone(DISPLAY_ZONE)
                        .toLocalDate(),
                investigated = candidate.investigated,
            )
        }
    }

    fun getCandidate(
        investigatorId: Long,
        candidateId: Long,
    ): InvestigationCandidateDetailResponse {
        val review = reviewQueryService.getForwarded(candidateId)
        val cluster = clusterQueryService.getCluster(candidateId)
        val evidence = clusterEvidenceQueryService.getEvidence(candidateId)
        val sameProductIds =
            reviewQueryService.filterForwarded(clusterQueryService.getSameProductClusterIds(cluster)).sorted()
        val processorId = checkNotNull(review.processorId) { "전달된 후보에 처리자가 없다: $candidateId" }
        return InvestigationCandidateDetailResponse(
            candidateId = cluster.id,
            productId = cluster.productId,
            productName = productQueryService.getNames(listOf(cluster.productId)).getValue(cluster.productId),
            score = cluster.suspicionScore.toDisplayScore(),
            forwardedAt = checkNotNull(review.processedAt) { "전달된 후보에 처리 시각이 없다: $candidateId" },
            forwardedBy = memberQueryService.getName(processorId),
            adminMemo = review.reason.orEmpty(),
            sameProductClusters = sameProductIds.map(::SameProductClusterResponse),
            signals = evidence.signals,
            graph = evidence.graph,
            investigation =
                candidateInvestigationRepository
                    .findFirstByInvestigatorIdAndReviewIdAndResultIsNotNullOrderByIdDesc(investigatorId, review.id)
                    ?.let(MyInvestigationResponse::from),
        )
    }

    private companion object {
        // 저장은 UTC지만 전달일은 화면에 날짜만 보이므로 한국 날짜로 바꾼다.
        val DISPLAY_ZONE: ZoneId = ZoneId.of("Asia/Seoul")
    }
}
