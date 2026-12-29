package com.vidi.domain.analysis.service

import com.vidi.domain.analysis.entity.EvidenceViewLog
import com.vidi.domain.analysis.entity.EvidenceViewType
import com.vidi.domain.analysis.repository.EvidenceViewLogRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class EvidenceViewLogCommandService(
    private val evidenceViewLogRepository: EvidenceViewLogRepository,
    private val clusterQueryService: ClusterQueryService,
) {
    @Transactional
    fun record(
        viewerId: Long,
        candidateId: Long,
        viewType: EvidenceViewType,
    ) {
        evidenceViewLogRepository.save(
            EvidenceViewLog(viewerId, clusterQueryService.getCluster(candidateId), viewType),
        )
    }
}
