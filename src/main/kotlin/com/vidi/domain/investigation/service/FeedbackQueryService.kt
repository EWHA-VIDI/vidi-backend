package com.vidi.domain.investigation.service

import com.vidi.domain.analysis.service.ClusterQueryService
import com.vidi.domain.investigation.dto.FeedbackResponse
import com.vidi.domain.investigation.repository.CandidateFeedbackRepository
import com.vidi.domain.member.service.MemberQueryService
import com.vidi.domain.product.service.ProductQueryService
import com.vidi.global.response.PageResponse
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/** 관리자가 보는 조사관 피드백. 조사관의 판단 결과와 근거는 넣지 않는다. */
@Service
@Transactional(readOnly = true)
class FeedbackQueryService(
    private val candidateFeedbackRepository: CandidateFeedbackRepository,
    private val clusterQueryService: ClusterQueryService,
    private val productQueryService: ProductQueryService,
    private val memberQueryService: MemberQueryService,
) {
    fun getFeedbacks(
        candidateId: Long?,
        pageable: Pageable,
    ): PageResponse<FeedbackResponse> {
        val feedbacks = candidateFeedbackRepository.findLatest(candidateId, pageable)
        val clusters = clusterQueryService.getClusters(feedbacks.content.map { it.clusterId }.toSet())
        val productNames = productQueryService.getNames(clusters.values.map { it.productId })
        val investigatorNames = memberQueryService.getNames(feedbacks.content.map { it.investigatorId })
        return PageResponse.from(feedbacks) { feedback ->
            FeedbackResponse(
                feedbackId = feedback.id,
                candidateId = feedback.clusterId,
                productName = productNames.getValue(clusters.getValue(feedback.clusterId).productId),
                content = feedback.content,
                investigatorName = investigatorNames.getValue(feedback.investigatorId),
                createdAt = feedback.createdAt,
            )
        }
    }
}
