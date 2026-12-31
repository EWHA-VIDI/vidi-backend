package com.vidi.domain.analysis.service

import com.vidi.domain.analysis.dto.CandidateDetailResponse
import com.vidi.domain.analysis.dto.CandidateSummaryResponse
import com.vidi.domain.analysis.dto.SameProductCandidateResponse
import com.vidi.domain.analysis.dto.toDisplayScore
import com.vidi.domain.analysis.entity.AnalysisRunStatus
import com.vidi.domain.analysis.entity.SuspectCluster
import com.vidi.domain.analysis.repository.SuspectClusterRepository
import com.vidi.domain.member.service.MemberQueryService
import com.vidi.domain.product.service.ProductQueryService
import com.vidi.domain.review.dto.ReviewDecision
import com.vidi.domain.review.dto.ReviewResultResponse
import com.vidi.domain.review.dto.ReviewStatus
import com.vidi.domain.review.entity.CandidateReview
import com.vidi.domain.review.service.ReviewQueryService
import com.vidi.global.error.BusinessException
import com.vidi.global.error.ErrorCode
import com.vidi.global.response.PageResponse
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDate
import java.time.ZoneId

/** 관리자가 보는 탐지 후보. 적재가 끝난 실행의 후보만 공개한다. */
@Service
@Transactional(readOnly = true)
class CandidateQueryService(
    private val suspectClusterRepository: SuspectClusterRepository,
    private val clusterEvidenceQueryService: ClusterEvidenceQueryService,
    private val reviewQueryService: ReviewQueryService,
    private val productQueryService: ProductQueryService,
    private val memberQueryService: MemberQueryService,
) {
    fun getCandidates(
        status: ReviewStatus?,
        pageable: Pageable,
    ): PageResponse<CandidateSummaryResponse> {
        val clusters = suspectClusterRepository.findPublished(status?.entityStatus, pageable)
        val reviews = reviewQueryService.getReviews(clusters.content.map { it.id })
        val productNames = productQueryService.getNames(clusters.content.map { it.productId })
        return PageResponse.from(clusters) { cluster ->
            CandidateSummaryResponse(
                candidateId = cluster.id,
                productId = cluster.productId,
                productName = productNames.getValue(cluster.productId),
                score = cluster.suspicionScore.toDisplayScore(),
                commentCount = cluster.commentCount,
                accountCount = cluster.accountCount,
                detectedAt = detectedAt(cluster),
                reviewStatus = ReviewStatus.from(reviews.getValue(cluster.id).status),
            )
        }
    }

    fun getCandidate(candidateId: Long): CandidateDetailResponse {
        val cluster =
            suspectClusterRepository.findByIdAndAnalysisRunStatus(candidateId, AnalysisRunStatus.DONE)
                ?: throw BusinessException(ErrorCode.NOT_FOUND, message = "published candidate $candidateId not found")
        val review = reviewQueryService.getReview(candidateId)
        val evidence = clusterEvidenceQueryService.getEvidence(candidateId)
        val result = reviewResult(review)
        return CandidateDetailResponse(
            candidateId = cluster.id,
            productId = cluster.productId,
            productName = productQueryService.getNames(listOf(cluster.productId)).getValue(cluster.productId),
            score = cluster.suspicionScore.toDisplayScore(),
            detectedAt = detectedAt(cluster),
            reviewStatus = ReviewStatus.from(review.status),
            readOnly = result != null,
            sameProductClusters = sameProductCandidates(cluster),
            signals = evidence.signals,
            graph = evidence.graph,
            review = result,
        )
    }

    private fun sameProductCandidates(cluster: SuspectCluster): List<SameProductCandidateResponse> =
        suspectClusterRepository
            .findAllByProductIdAndAnalysisRunStatusOrderById(cluster.productId, AnalysisRunStatus.DONE)
            .filter { it.id != cluster.id }
            .map { SameProductCandidateResponse(it.id) }

    private fun reviewResult(review: CandidateReview): ReviewResultResponse? =
        ReviewDecision.from(review.status)?.let { decision ->
            val processorId = checkNotNull(review.processorId) { "처리된 후보에 처리자가 없다: ${review.clusterId}" }
            ReviewResultResponse(
                reviewId = review.id,
                decision = decision,
                comment = review.reason.orEmpty(),
                reviewerName = memberQueryService.getName(processorId),
                reviewedAt = checkNotNull(review.processedAt) { "처리된 후보에 처리 시각이 없다: ${review.clusterId}" },
            )
        }

    private fun detectedAt(cluster: SuspectCluster): LocalDate =
        checkNotNull(cluster.analysisRun.finishedAt) { "끝난 실행에 종료 시각이 없다: ${cluster.analysisRun.id}" }
            .atZone(DISPLAY_ZONE)
            .toLocalDate()

    private companion object {
        val DISPLAY_ZONE: ZoneId = ZoneId.of("Asia/Seoul")
    }
}
