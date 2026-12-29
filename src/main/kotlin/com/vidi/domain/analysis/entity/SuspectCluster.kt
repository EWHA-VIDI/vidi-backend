package com.vidi.domain.analysis.entity

import com.vidi.global.entity.BaseCreatedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.FetchType
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table
import java.math.BigDecimal

/**
 * 바이럴 의심 군집. earlyShare는 집중 구간에 달린 군집 댓글 비율, baselineEarlyShare는 후보에 들지 않은 같은 제품 댓글의 집중 구간 비율이다.
 *
 * 파이프라인이 정한 값을 그대로 받는 생성자라 LongParameterList를 이 클래스에서만 끈다.
 */
@Suppress("LongParameterList")
@Entity
@Table(name = "suspect_cluster")
class SuspectCluster(
    analysisRun: AnalysisRun,
    productId: Long,
    suspicionScore: BigDecimal,
    accountCount: Int,
    commentCount: Int,
    videoCount: Int,
    earlyShare: BigDecimal? = null,
    baselineEarlyShare: BigDecimal? = null,
) : BaseCreatedEntity() {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "cluster_id")
    var id: Long = 0L
        protected set

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "analysis_run_id", nullable = false)
    var analysisRun: AnalysisRun = analysisRun
        protected set

    @Column(name = "product_id", nullable = false)
    var productId: Long = productId
        protected set

    @Column(name = "suspicion_score", nullable = false, precision = 5, scale = 4)
    var suspicionScore: BigDecimal = suspicionScore
        protected set

    @Column(name = "account_count", nullable = false)
    var accountCount: Int = accountCount
        protected set

    @Column(name = "comment_count", nullable = false)
    var commentCount: Int = commentCount
        protected set

    @Column(name = "video_count", nullable = false)
    var videoCount: Int = videoCount
        protected set

    @Column(name = "baseline_early_share", precision = 3, scale = 2)
    var baselineEarlyShare: BigDecimal? = baselineEarlyShare
        protected set

    @Column(name = "early_share", precision = 3, scale = 2)
    var earlyShare: BigDecimal? = earlyShare
        protected set
}
