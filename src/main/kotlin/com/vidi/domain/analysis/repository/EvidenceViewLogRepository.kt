package com.vidi.domain.analysis.repository

import com.vidi.domain.analysis.entity.EvidenceViewLog
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.domain.Specification
import org.springframework.data.jpa.repository.EntityGraph
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.JpaSpecificationExecutor

interface EvidenceViewLogRepository :
    JpaRepository<EvidenceViewLog, Long>,
    JpaSpecificationExecutor<EvidenceViewLog> {
    @EntityGraph(attributePaths = ["cluster"])
    override fun findAll(
        spec: Specification<EvidenceViewLog>,
        pageable: Pageable,
    ): Page<EvidenceViewLog>
}
