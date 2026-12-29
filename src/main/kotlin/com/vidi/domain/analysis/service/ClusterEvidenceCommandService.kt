package com.vidi.domain.analysis.service

import com.vidi.domain.analysis.dto.EvidenceFile
import com.vidi.domain.analysis.dto.EvidenceLawMatch
import com.vidi.domain.analysis.entity.ClusterAccount
import com.vidi.domain.analysis.entity.ClusterLawExpression
import com.vidi.domain.analysis.entity.ClusterLawMatch
import com.vidi.domain.analysis.entity.ClusterTimeBucket
import com.vidi.domain.analysis.entity.ClusterVideo
import com.vidi.domain.analysis.entity.SuspectCluster
import com.vidi.domain.analysis.repository.ClusterAccountRepository
import com.vidi.domain.analysis.repository.ClusterLawExpressionRepository
import com.vidi.domain.analysis.repository.ClusterLawMatchRepository
import com.vidi.domain.analysis.repository.ClusterTimeBucketRepository
import com.vidi.domain.analysis.repository.ClusterVideoRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class ClusterEvidenceCommandService(
    private val clusterVideoRepository: ClusterVideoRepository,
    private val clusterAccountRepository: ClusterAccountRepository,
    private val clusterTimeBucketRepository: ClusterTimeBucketRepository,
    private val clusterLawMatchRepository: ClusterLawMatchRepository,
    private val clusterLawExpressionRepository: ClusterLawExpressionRepository,
) {
    /** 파이프라인이 군집 단위로 집계한 영상, 계정, 시간대, 법령 관련 표현을 저장한다. */
    @Transactional
    fun saveEvidence(
        cluster: SuspectCluster,
        evidence: EvidenceFile,
    ) {
        clusterVideoRepository.saveAll(
            evidence.graph.videos.map { ClusterVideo(cluster, it.videoId, it.label, it.accountCount) },
        )
        clusterAccountRepository.saveAll(
            evidence.accounts.map {
                ClusterAccount(cluster, it.accountLabel, it.accountAgeDays, it.commentCount, it.videoCount)
            },
        )
        clusterTimeBucketRepository.saveAll(
            evidence.timeline.buckets.map { ClusterTimeBucket(cluster, it.fromHour, it.commentCount) },
        )
        saveLawMatches(cluster, evidence.laws.matches)
    }

    private fun saveLawMatches(
        cluster: SuspectCluster,
        matches: List<EvidenceLawMatch>,
    ) {
        val saved = clusterLawMatchRepository.saveAll(matches.map { ClusterLawMatch(cluster, it.type, it.count) })
        clusterLawExpressionRepository.saveAll(
            saved.zip(matches).flatMap { (lawMatch, match) ->
                match.expressions.map { ClusterLawExpression(lawMatch, it.commentId, it.text) }
            },
        )
    }
}
