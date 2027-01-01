package com.vidi.domain.investigation.service

import com.vidi.domain.investigation.dto.FeedbackCreateResponse
import com.vidi.domain.investigation.entity.CandidateFeedback
import com.vidi.domain.investigation.repository.CandidateFeedbackRepository
import com.vidi.domain.review.service.ReviewQueryService
import jakarta.persistence.EntityManager
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class FeedbackCommandService(
    private val candidateFeedbackRepository: CandidateFeedbackRepository,
    private val reviewQueryService: ReviewQueryService,
    private val entityManager: EntityManager,
) {
    /** 전달된 후보에 의견을 남긴다. 보낼 때마다 새로 쌓인다. */
    @Transactional
    fun create(
        investigatorId: Long,
        candidateId: Long,
        content: String,
    ): FeedbackCreateResponse {
        val review = reviewQueryService.getForwarded(candidateId)
        val feedback =
            candidateFeedbackRepository.saveAndFlush(CandidateFeedback(investigatorId, review.clusterId, content))
        // 서버 시각은 마이크로초보다 정밀할 수 있어, 목록 조회와 같은 값을 주려고 저장된 시각을 다시 읽는다.
        entityManager.refresh(feedback)
        return FeedbackCreateResponse.from(feedback)
    }
}
