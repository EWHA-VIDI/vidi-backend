package com.vidi.domain.analysis.entity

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
 * 군집에 속한 댓글. similarity는 탐지기가 계산한, 군집 안 다른 계정 댓글과의 가장 높은 유사도다.
 * content는 분석 당시 원문이다. comment의 원문은 다시 수집하면 바뀌어 공통 표현 위치와 어긋날 수 있다.
 *
 * 파이프라인이 정한 값을 그대로 받는 생성자라 LongParameterList를 이 클래스에서만 끈다.
 */
@Suppress("LongParameterList")
@Entity
@Table(name = "cluster_member")
class ClusterMember(
    cluster: SuspectCluster,
    commentId: String,
    similarity: BigDecimal? = null,
    accountLabel: String? = null,
    videoLabel: String? = null,
    minutesAfterUpload: Int? = null,
    content: String? = null,
) {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "cluster_member_id")
    var id: Long = 0L
        protected set

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cluster_id", nullable = false)
    var cluster: SuspectCluster = cluster
        protected set

    @Column(name = "comment_id", nullable = false, length = 67)
    var commentId: String = commentId
        protected set

    @Column(name = "similarity", precision = 3, scale = 2)
    var similarity: BigDecimal? = similarity
        protected set

    @Column(name = "account_label", length = 20)
    var accountLabel: String? = accountLabel
        protected set

    @Column(name = "video_label", length = 20)
    var videoLabel: String? = videoLabel
        protected set

    @Column(name = "minutes_after_upload")
    var minutesAfterUpload: Int? = minutesAfterUpload
        protected set

    @Column(name = "content", columnDefinition = "TEXT")
    var content: String? = content
        protected set
}
