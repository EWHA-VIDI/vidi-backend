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
import java.time.Instant

/**
 * 분석 실행 한 번.
 */
@Entity
@Table(name = "analysis_run")
class AnalysisRun(
    topicId: Long,
    status: AnalysisRunStatus = AnalysisRunStatus.RUNNING,
    targetVideoCount: Int? = null,
    targetCommentCount: Int? = null,
    startedAt: Instant,
    finishedAt: Instant? = null,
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
}
