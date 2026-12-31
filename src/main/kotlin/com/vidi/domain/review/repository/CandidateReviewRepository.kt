package com.vidi.domain.review.repository

import com.vidi.domain.review.entity.CandidateReview
import com.vidi.domain.review.entity.CandidateReviewStatus
import org.springframework.data.jpa.repository.JpaRepository

interface CandidateReviewRepository : JpaRepository<CandidateReview, Long> {
    fun findFirstByClusterIdAndStatusOrderByIdDesc(
        clusterId: Long,
        status: CandidateReviewStatus,
    ): CandidateReview?

    fun findAllByClusterIdInAndStatus(
        clusterIds: Collection<Long>,
        status: CandidateReviewStatus,
    ): List<CandidateReview>

    fun findByClusterId(clusterId: Long): CandidateReview?

    fun findAllByClusterIdIn(clusterIds: Collection<Long>): List<CandidateReview>
}
