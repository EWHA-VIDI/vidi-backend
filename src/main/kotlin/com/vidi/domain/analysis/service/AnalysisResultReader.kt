package com.vidi.domain.analysis.service

import com.vidi.domain.analysis.dto.AnalysisResult
import com.vidi.domain.analysis.dto.Candidate
import com.vidi.domain.analysis.dto.CandidateFile
import com.vidi.domain.analysis.dto.EvidenceComment
import com.vidi.domain.analysis.dto.EvidenceFile
import com.vidi.domain.analysis.dto.ManifestFile
import com.vidi.domain.analysis.dto.RunManifest
import com.vidi.domain.analysis.entity.SourceKind
import com.vidi.domain.youtube.dto.CollectedRows
import org.springframework.stereotype.Component
import software.amazon.awssdk.services.s3.S3Client
import tools.jackson.databind.json.JsonMapper
import tools.jackson.module.kotlin.readValue
import java.security.MessageDigest
import java.time.Clock
import java.util.HexFormat

/**
 * S3의 분석 결과를 읽고 manifest와 맞는지 검증한다. 맞지 않으면 예외를 던져 적재하지 않는다.
 *
 * 예외 메시지에는 파일 경로만 넣는다. 파일 내용에는 댓글 원문이 들어 있다.
 */
@Component
class AnalysisResultReader(
    private val s3Client: S3Client,
    private val jsonMapper: JsonMapper,
    private val clock: Clock,
) {
    fun read(
        bucket: String,
        runId: String,
    ): AnalysisResult {
        val prefix = "runs/$runId"
        val manifest = jsonMapper.readValue<RunManifest>(download(bucket, "$prefix/$MANIFEST_NAME"))
        require(manifest.schemaVersion == SCHEMA_VERSION && manifest.kind == MANIFEST_KIND) {
            "지원하지 않는 manifest: $runId"
        }
        require(manifest.runId == runId) { "manifest의 runId가 경로와 다름: $runId" }

        val files = manifest.files.associate { it.path to verifiedContent(bucket, prefix, it) }
        val candidates = jsonMapper.readValue<CandidateFile>(files.getFile("candidates.json"))
        val rows = jsonMapper.readValue<CollectedRows>(files.getFile("rows.json"))
        requireSameRun("candidates.json", runId, candidates.schemaVersion, candidates.runId)
        requireSameRun("rows.json", runId, rows.schemaVersion, rows.runId)
        require(candidates.sourceKind == SourceKind.SYNTHETIC || manifest.expiresAt > clock.instant()) {
            "보관 기한이 지난 결과: $runId"
        }

        val keys = candidates.candidates.map { it.candidateKey }
        require(keys.size == keys.toSet().size) { "후보 번호가 겹치는 결과: $runId" }

        // 빠진 댓글이 이전 실행에서 이미 저장됐으면 FK로는 걸러지지 않는다.
        val collected = rows.comments.map { it.commentId }.toSet()
        require(candidates.candidates.all { collected.containsAll(it.commentIds) }) { "rows.json에 없는 후보 댓글: $runId" }

        val evidences = candidates.candidates.associate { it.candidateKey to readEvidence(files, runId, it) }
        // 집중 구간 길이는 실행에 하나만 저장한다.
        val windows = evidences.values.map { it.timeline.earlyWindowHours.stripTrailingZeros() }.toSet()
        require(windows.size <= 1) { "집중 구간 길이가 섞인 결과: $runId" }

        return AnalysisResult(manifest = manifest, candidates = candidates, rows = rows, evidences = evidences)
    }

    private fun readEvidence(
        files: Map<String, ByteArray>,
        runId: String,
        candidate: Candidate,
    ): EvidenceFile {
        val evidence = jsonMapper.readValue<EvidenceFile>(files.getFile(candidate.evidenceFile))
        requireSameRun(candidate.evidenceFile, runId, evidence.schemaVersion, evidence.runId)
        require(evidence.candidateKey == candidate.candidateKey && evidence.productId == candidate.productId) {
            "다른 후보의 증거 파일: ${candidate.evidenceFile}"
        }
        val evidenceIds = evidence.comments.map { it.commentId }
        require(evidenceIds.size == candidate.commentIds.size && evidenceIds.toSet() == candidate.commentIds.toSet()) {
            "후보와 댓글이 다른 증거 파일: ${candidate.evidenceFile}"
        }
        require(evidence.signals.values.all { it.evidences.size == 1 }) {
            "근거 문장이 하나가 아닌 증거 파일: ${candidate.evidenceFile}"
        }
        require(evidence.comments.all { it.hasValidExpressions() }) { "공통 표현 위치가 잘못된 증거 파일: ${candidate.evidenceFile}" }
        return evidence
    }

    private fun EvidenceComment.hasValidExpressions(): Boolean =
        commonExpressions.all { it.start >= 0 && it.start < it.end && it.end <= text.length }

    private fun verifiedContent(
        bucket: String,
        prefix: String,
        file: ManifestFile,
    ): ByteArray {
        val content = download(bucket, "$prefix/${file.path}")
        val sha256 = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content))
        require(content.size.toLong() == file.size && sha256 == file.sha256) { "manifest와 내용이 다른 파일: ${file.path}" }
        return content
    }

    private fun download(
        bucket: String,
        key: String,
    ): ByteArray = s3Client.getObjectAsBytes { it.bucket(bucket).key(key) }.asByteArray()

    private fun requireSameRun(
        name: String,
        runId: String,
        schemaVersion: String,
        fileRunId: String,
    ) = require(schemaVersion == SCHEMA_VERSION && fileRunId == runId) { "버전이나 runId가 다른 파일: $name" }

    private fun Map<String, ByteArray>.getFile(name: String): ByteArray =
        requireNotNull(this["$RESULT_DIR/$name"]) { "manifest에 없는 파일: $name" }

    companion object {
        const val MANIFEST_NAME = "run-manifest.json"
        private const val RESULT_DIR = "analysis/schema_v1"
        private const val SCHEMA_VERSION = "v1"
        private const val MANIFEST_KIND = "analysis"
    }
}
