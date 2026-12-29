package com.vidi.domain.investigation.service

import com.vidi.domain.investigation.dto.InvestigationSaveResponse
import com.vidi.domain.investigation.entity.InvestigationResult
import com.vidi.domain.investigation.repository.CandidateInvestigationRepository
import com.vidi.domain.review.service.ReviewQueryService
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.time.Instant
import java.time.temporal.ChronoUnit

@Service
class InvestigationCommandService(
    private val candidateInvestigationRepository: CandidateInvestigationRepository,
    private val reviewQueryService: ReviewQueryService,
    private val clock: Clock,
) {
    /** 본인 조사 결과를 저장한다. 이미 저장했으면 덮어쓴다. */
    @Transactional
    fun save(
        investigatorId: Long,
        candidateId: Long,
        result: InvestigationResult,
        reason: String,
    ): InvestigationSaveResponse {
        val review = reviewQueryService.getForwarded(candidateId)
        // DATETIME(6)에 저장되는 값과 응답이 같도록 마이크로초까지만 쓴다.
        val savedAt = Instant.now(clock).truncatedTo(ChronoUnit.MICROS)
        candidateInvestigationRepository.upsertResult(investigatorId, review.id, result.name, reason, savedAt)
        return InvestigationSaveResponse(candidateId, result, reason, savedAt)
    }
}
