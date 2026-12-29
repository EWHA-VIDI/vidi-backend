package com.vidi.domain.analysis.dto

import com.vidi.domain.analysis.entity.SignalType
import com.vidi.domain.youtube.dto.CollectedRows
import java.math.BigDecimal
import java.time.Instant

/**
 * S3에서 읽어 검증을 마친 분석 결과. evidences의 키는 후보 번호(candidateKey)다.
 */
data class AnalysisResult(
    val manifest: RunManifest,
    val candidates: CandidateFile,
    val rows: CollectedRows,
    val evidences: Map<String, EvidenceFile>,
)

/**
 * 업로드가 끝났다는 표시. 형식은 vidi-data의 run-manifest v1을 따른다.
 */
data class RunManifest(
    val schemaVersion: String,
    val kind: String,
    val runId: String,
    val topicId: Long,
    val generatedAt: Instant,
    val expiresAt: Instant,
    val files: List<ManifestFile>,
)

data class ManifestFile(
    val path: String,
    val size: Long,
    val sha256: String,
)

/**
 * 후보 목록. 형식은 vidi-data의 증거 JSON v1 `candidates.json`을 따른다.
 */
data class CandidateFile(
    val schemaVersion: String,
    val runId: String,
    val sourceKind: String,
    val targetVideoCount: Int,
    val targetCommentCount: Int,
    val candidates: List<Candidate>,
)

data class Candidate(
    val candidateKey: String,
    val productId: String,
    val productName: String,
    val suspicionScore: BigDecimal,
    val accountCount: Int,
    val commentCount: Int,
    val videoCount: Int,
    val commentIds: List<String>,
    val evidenceFile: String,
)

/**
 * 후보 하나의 증거 파일 가운데 저장하는 값. 형식은 vidi-data의 증거 JSON v1을 따른다.
 */
data class EvidenceFile(
    val schemaVersion: String,
    val runId: String,
    val candidateKey: String,
    val productId: String,
    val signals: Map<String, EvidenceSignal>,
    val graph: EvidenceGraph,
    val comments: List<EvidenceComment>,
    val timeline: EvidenceTimeline,
    val accounts: List<EvidenceAccount>,
    val laws: EvidenceLaws,
)

data class EvidenceSignal(
    val signalType: SignalType,
    val value: BigDecimal,
    val contribution: BigDecimal,
    val met: Boolean,
    val evidences: List<String>,
)

data class EvidenceGraph(
    val videos: List<EvidenceVideo>,
)

data class EvidenceVideo(
    val label: String,
    val videoId: String,
    val accountCount: Int,
)

data class EvidenceComment(
    val commentId: String,
    val accountLabel: String,
    val videoLabel: String,
    val minutesAfterUpload: Int,
    val similarity: BigDecimal?,
    val text: String,
    val commonExpressions: List<EvidenceTextRange>,
)

data class EvidenceTextRange(
    val start: Int,
    val end: Int,
)

data class EvidenceTimeline(
    val bucketHours: Int,
    val buckets: List<EvidenceTimeBucket>,
    val earlyShare: BigDecimal?,
    val baselineEarlyShare: BigDecimal?,
)

data class EvidenceTimeBucket(
    val fromHour: Int,
    val commentCount: Int,
)

data class EvidenceAccount(
    val accountLabel: String,
    val accountAgeDays: Int?,
    val commentCount: Int,
    val videoCount: Int,
)

data class EvidenceLaws(
    val matches: List<EvidenceLawMatch>,
)

data class EvidenceLawMatch(
    val type: String,
    val count: Int,
    val expressions: List<EvidenceLawExpression>,
)

data class EvidenceLawExpression(
    val text: String,
    val commentId: String,
)
