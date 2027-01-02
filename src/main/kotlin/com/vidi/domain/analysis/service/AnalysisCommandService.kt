package com.vidi.domain.analysis.service

import com.vidi.domain.analysis.dto.AnalysisResult
import com.vidi.domain.analysis.dto.EvidenceSignal
import com.vidi.domain.analysis.entity.AnalysisRun
import com.vidi.domain.analysis.entity.AnalysisRunStatus
import com.vidi.domain.analysis.entity.ClusterSignal
import com.vidi.domain.analysis.entity.SuspectCluster
import com.vidi.domain.analysis.repository.AnalysisRunRepository
import com.vidi.domain.analysis.repository.ClusterSignalRepository
import com.vidi.domain.analysis.repository.SuspectClusterRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

@Service
class AnalysisCommandService(
    private val analysisRunRepository: AnalysisRunRepository,
    private val suspectClusterRepository: SuspectClusterRepository,
    private val clusterSignalRepository: ClusterSignalRepository,
    private val clusterCommentCommandService: ClusterCommentCommandService,
) {
    /**
     * 분석 실행과 후보, 후보별 증거를 저장하고 후보 ID를 돌려준다.
     *
     * @param productIds 제품 사전 ID별 product ID
     */
    @Transactional
    fun saveResult(
        result: AnalysisResult,
        productIds: Map<String, Long>,
    ): List<Long> {
        val run = analysisRunRepository.save(newRun(result))
        return result.candidates.candidates.map { candidate ->
            val evidence = result.evidences.getValue(candidate.candidateKey)
            val cluster =
                suspectClusterRepository.save(
                    SuspectCluster(
                        analysisRun = run,
                        productId = productIds.getValue(candidate.productId),
                        suspicionScore = candidate.suspicionScore,
                        accountCount = candidate.accountCount,
                        commentCount = candidate.commentCount,
                        videoCount = candidate.videoCount,
                        earlyShare = evidence.timeline.earlyShare,
                        baselineEarlyShare = evidence.timeline.baselineEarlyShare,
                    ),
                )
            clusterSignalRepository.saveAll(evidence.signals.values.map { newSignal(cluster, it) })
            clusterCommentCommandService.saveComments(cluster, evidence.comments)
            cluster.id
        }
    }

    private fun newSignal(
        cluster: SuspectCluster,
        signal: EvidenceSignal,
    ): ClusterSignal =
        ClusterSignal(
            cluster = cluster,
            signalType = signal.signalType,
            signalValue = signal.value,
            contribution = signal.contribution,
            evidence = signal.evidences.single(),
        )

    private fun newRun(result: AnalysisResult): AnalysisRun =
        AnalysisRun(
            topicId = result.manifest.topicId,
            status = AnalysisRunStatus.DONE,
            targetVideoCount = result.candidates.targetVideoCount,
            targetCommentCount = result.candidates.targetCommentCount,
            startedAt = startedAt(result.manifest.runId),
            finishedAt = result.manifest.generatedAt,
            sourceRunId = result.manifest.runId,
            sourceKind = result.candidates.sourceKind,
            earlyWindowHours =
                result.evidences.values
                    .firstOrNull()
                    ?.timeline
                    ?.earlyWindowHours,
            expiresAt = result.manifest.expiresAt,
        )

    // 실행 ID는 실행을 시작한 UTC 시각으로 만든다.
    private fun startedAt(runId: String): Instant = LocalDateTime.parse(runId, RUN_ID_FORMAT).toInstant(ZoneOffset.UTC)

    companion object {
        private val RUN_ID_FORMAT = DateTimeFormatter.ofPattern("'run_'yyyyMMdd'T'HHmmss'Z'")
    }
}
