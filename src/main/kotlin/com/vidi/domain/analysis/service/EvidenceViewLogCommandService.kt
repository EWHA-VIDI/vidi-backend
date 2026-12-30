package com.vidi.domain.analysis.service

import com.vidi.domain.analysis.entity.EvidenceViewLog
import com.vidi.domain.analysis.entity.EvidenceViewType
import com.vidi.domain.analysis.repository.EvidenceViewLogRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.time.Duration

@Service
class EvidenceViewLogCommandService(
    private val evidenceViewLogRepository: EvidenceViewLogRepository,
    private val clusterQueryService: ClusterQueryService,
    private val clock: Clock,
) {
    /** 페이지로 나뉜 탭의 열람을 남긴다. 이어서 넘긴 페이지는 남기지 않고, 최근 기록 없이 바로 연 페이지는 남긴다. */
    @Transactional
    fun recordPage(
        viewerId: Long,
        candidateId: Long,
        viewType: EvidenceViewType,
        page: Int,
    ) {
        if (page > 0 && hasRecentView(viewerId, candidateId, viewType)) return
        record(viewerId, candidateId, viewType)
    }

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

    private fun hasRecentView(
        viewerId: Long,
        candidateId: Long,
        viewType: EvidenceViewType,
    ) = evidenceViewLogRepository.existsByViewerIdAndClusterIdAndViewTypeAndCreatedAtAfter(
        viewerId,
        candidateId,
        viewType,
        clock.instant().minus(VIEW_WINDOW),
    )

    private companion object {
        // 이 시간 안에 남긴 기록이 있으면 같은 열람에서 페이지를 넘긴 것으로 본다.
        val VIEW_WINDOW: Duration = Duration.ofMinutes(30)
    }
}
