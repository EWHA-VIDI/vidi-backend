package com.vidi.domain.analysis.service

import com.vidi.domain.analysis.repository.AnalysisRunRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
@Transactional(readOnly = true)
class AnalysisRunQueryService(
    private val analysisRunRepository: AnalysisRunRepository,
) {
    fun isIngested(sourceRunId: String): Boolean = analysisRunRepository.existsBySourceRunId(sourceRunId)
}
