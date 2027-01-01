package com.vidi.domain.analysis.service

import com.vidi.domain.analysis.dto.CandidateSummaryResponse
import com.vidi.domain.analysis.dto.toDisplayScore
import com.vidi.domain.analysis.entity.SuspectCluster
import com.vidi.domain.analysis.repository.SuspectClusterRepository
import com.vidi.domain.product.service.ProductQueryService
import com.vidi.domain.review.dto.ReviewStatus
import com.vidi.domain.review.service.ReviewQueryService
import com.vidi.global.response.PageResponse
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant

/** 관리자가 보는 탐지 후보. 적재가 끝난 실행의 후보만 공개한다. */
@Service
@Transactional(readOnly = true)
class CandidateQueryService(
    private val suspectClusterRepository: SuspectClusterRepository,
    private val reviewQueryService: ReviewQueryService,
    private val productQueryService: ProductQueryService,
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

    private fun detectedAt(cluster: SuspectCluster): Instant =
        checkNotNull(cluster.analysisRun.finishedAt) { "끝난 실행에 종료 시각이 없다: ${cluster.analysisRun.id}" }
}
