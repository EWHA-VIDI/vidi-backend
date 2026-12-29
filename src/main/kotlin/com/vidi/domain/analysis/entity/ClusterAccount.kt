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

/**
 * 군집에 댓글을 단 계정. 채널 ID 대신 군집 안에서만 쓰는 익명 라벨을 둔다.
 */
@Entity
@Table(name = "cluster_account")
class ClusterAccount(
    cluster: SuspectCluster,
    label: String,
    accountAgeDays: Int?,
    commentCount: Int,
    videoCount: Int,
) {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "cluster_account_id")
    var id: Long = 0L
        protected set

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cluster_id", nullable = false)
    var cluster: SuspectCluster = cluster
        protected set

    @Column(name = "label", nullable = false, length = 20)
    var label: String = label
        protected set

    @Column(name = "account_age_days")
    var accountAgeDays: Int? = accountAgeDays
        protected set

    @Column(name = "comment_count", nullable = false)
    var commentCount: Int = commentCount
        protected set

    @Column(name = "video_count", nullable = false)
    var videoCount: Int = videoCount
        protected set
}
