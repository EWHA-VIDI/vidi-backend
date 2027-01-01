package com.vidi.domain.review.service

import com.vidi.domain.review.entity.CandidateReview
import com.vidi.domain.review.repository.CandidateReviewRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class ReviewCommandService(
    private val candidateReviewRepository: CandidateReviewRepository,
) {
    /** 새 후보를 관리자의 1차 검토 대기(PENDING)로 올린다. */
    @Transactional
    fun openReviews(clusterIds: List<Long>) {
        candidateReviewRepository.saveAll(clusterIds.map { CandidateReview(clusterId = it) })
    }
}
