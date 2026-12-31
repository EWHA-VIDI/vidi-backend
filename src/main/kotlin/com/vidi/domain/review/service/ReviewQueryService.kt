package com.vidi.domain.review.service

import com.vidi.domain.review.entity.CandidateReview
import com.vidi.domain.review.entity.CandidateReviewStatus
import com.vidi.domain.review.repository.CandidateReviewRepository
import com.vidi.global.error.BusinessException
import com.vidi.global.error.ErrorCode
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
@Transactional(readOnly = true)
class ReviewQueryService(
    private val candidateReviewRepository: CandidateReviewRepository,
) {
    /** 조사관에게 전달된 후보의 검토. 대기·제외 후보는 있는지 드러나지 않게 없는 후보와 똑같이 NOT_FOUND로 처리한다. */
    fun getForwarded(clusterId: Long): CandidateReview =
        candidateReviewRepository.findFirstByClusterIdAndStatusOrderByIdDesc(clusterId, CandidateReviewStatus.FORWARD)
            ?: throw BusinessException(ErrorCode.NOT_FOUND, message = "forwarded candidate $clusterId not found")

    /** 주어진 군집 가운데 조사관에게 전달된 군집의 ID. */
    fun filterForwarded(clusterIds: Collection<Long>): Set<Long> =
        candidateReviewRepository
            .findAllByClusterIdInAndStatus(clusterIds, CandidateReviewStatus.FORWARD)
            .mapTo(mutableSetOf()) { it.clusterId }

    /** 상태와 관계없이 후보의 1차 검토. */
    fun getReview(clusterId: Long): CandidateReview =
        candidateReviewRepository.findByClusterId(clusterId)
            ?: throw BusinessException(ErrorCode.NOT_FOUND, message = "review of candidate $clusterId not found")

    /** 군집 ID별 1차 검토. */
    fun getReviews(clusterIds: Collection<Long>): Map<Long, CandidateReview> =
        candidateReviewRepository.findAllByClusterIdIn(clusterIds).associateBy { it.clusterId }
}
