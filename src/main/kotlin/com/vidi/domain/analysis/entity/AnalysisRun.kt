package com.vidi.domain.analysis.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.math.BigDecimal
import java.time.Instant

/**
 * 분석 실행 한 번. 파이프라인 결과를 적재한 실행은 sourceRunId에 파이프라인 실행 ID를 둔다.
 *
 * 파이프라인이 정한 값을 그대로 받는 생성자라 LongParameterList를 이 클래스에서만 끈다.
 */
@Suppress("LongParameterList")
@Entity
@Table(name = "analysis_run")
class AnalysisRun(
    topicId: Long,
    status: AnalysisRunStatus = AnalysisRunStatus.RUNNING,
    targetVideoCount: Int? = null,
    targetCommentCount: Int? = null,
    startedAt: Instant,
    finishedAt: Instant? = null,
    sourceRunId: String? = null,
    sourceKind: SourceKind? = null,
    earlyWindowHours: BigDecimal? = null,
    expiresAt: Instant? = null,
) {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "analysis_run_id")
    var id: Long = 0L
        protected set

    @Column(name = "topic_id", nullable = false)
    var topicId: Long = topicId
        protected set

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "status", nullable = false, length = 20)
    var status: AnalysisRunStatus = status
        protected set

    @Column(name = "target_video_count")
    var targetVideoCount: Int? = targetVideoCount
        protected set

    @Column(name = "target_comment_count")
    var targetCommentCount: Int? = targetCommentCount
        protected set

    @JdbcTypeCode(SqlTypes.TIMESTAMP)
    @Column(name = "started_at", nullable = false)
    var startedAt: Instant = startedAt
        protected set

    @JdbcTypeCode(SqlTypes.TIMESTAMP)
    @Column(name = "finished_at")
    var finishedAt: Instant? = finishedAt
        protected set

    @Column(name = "source_run_id", length = 20, unique = true)
    var sourceRunId: String? = sourceRunId
        protected set

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "source_kind", length = 20)
    var sourceKind: SourceKind? = sourceKind
        protected set

    @Column(name = "early_window_hours", precision = 5, scale = 2)
    var earlyWindowHours: BigDecimal? = earlyWindowHours
        protected set

    @JdbcTypeCode(SqlTypes.TIMESTAMP)
    @Column(name = "expires_at")
    var expiresAt: Instant? = expiresAt
        protected set
}
