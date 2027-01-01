package com.vidi.domain.review.service

import com.vidi.domain.analysis.service.ClusterQueryService
import com.vidi.domain.member.service.MemberQueryService
import com.vidi.domain.review.dto.ReviewDecision
import com.vidi.domain.review.dto.ReviewProcessResponse
import com.vidi.domain.review.dto.ReviewStatus
import com.vidi.domain.review.entity.CandidateReview
import com.vidi.domain.review.entity.CandidateReviewStatus
import com.vidi.domain.review.repository.CandidateReviewRepository
import com.vidi.global.error.BusinessException
import com.vidi.global.error.ErrorCode
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.time.Instant
import java.time.temporal.ChronoUnit

@Service
class ReviewCommandService(
    private val candidateReviewRepository: CandidateReviewRepository,
    private val clusterQueryService: ClusterQueryService,
    private val memberQueryService: MemberQueryService,
    private val clock: Clock,
) {
    /** 새 후보를 관리자의 1차 검토 대기(PENDING)로 올린다. */
    @Transactional
    fun openReviews(clusterIds: List<Long>) {
        candidateReviewRepository.saveAll(clusterIds.map { CandidateReview(clusterId = it) })
    }

    /** 검토 대기 후보를 전달하거나 제외한다. 먼저 처리된 후보면 기존 결정을 그대로 둔다. */
    @Transactional
    fun process(
        candidateId: Long,
        processorId: Long,
        decision: ReviewDecision,
        comment: String,
    ): ReviewProcessResponse {
        clusterQueryService.getPublishedCluster(candidateId)
        val review =
            candidateReviewRepository.findByClusterIdForUpdate(candidateId)
                ?: throw BusinessException(ErrorCode.NOT_FOUND, message = "review of candidate $candidateId not found")
        if (review.status != CandidateReviewStatus.PENDING) {
            throw BusinessException(
                ErrorCode.CANDIDATE_ALREADY_REVIEWED,
                message = "candidate $candidateId is already ${review.status}",
            )
        }
        // DATETIME(6)에 저장되는 값과 응답이 같도록 마이크로초까지만 쓴다.
        val reviewedAt = Instant.now(clock).truncatedTo(ChronoUnit.MICROS)
        review.process(decision.entityStatus, processorId, comment, reviewedAt)
        return ReviewProcessResponse(
            reviewId = review.id,
            candidateId = candidateId,
            reviewStatus = ReviewStatus.from(decision.entityStatus),
            decision = decision,
            comment = comment,
            reviewerName = memberQueryService.getName(processorId),
            reviewedAt = reviewedAt,
        )
    }
}
