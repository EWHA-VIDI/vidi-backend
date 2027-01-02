package com.vidi.domain.analysis.repository

import com.vidi.domain.analysis.entity.AnalysisRun
import org.springframework.data.jpa.repository.JpaRepository

interface AnalysisRunRepository : JpaRepository<AnalysisRun, Long> {
    fun existsBySourceRunId(sourceRunId: String): Boolean
}
