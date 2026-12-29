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
 * 군집 댓글이 달린 영상. label은 계정 수가 많은 순서로 V1부터 붙인다.
 */
@Entity
@Table(name = "cluster_video")
class ClusterVideo(
    cluster: SuspectCluster,
    videoId: String,
    label: String,
    accountCount: Int,
) {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "cluster_video_id")
    var id: Long = 0L
        protected set

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cluster_id", nullable = false)
    var cluster: SuspectCluster = cluster
        protected set

    @Column(name = "video_id", nullable = false, length = 20)
    var videoId: String = videoId
        protected set

    @Column(name = "label", nullable = false, length = 20)
    var label: String = label
        protected set

    @Column(name = "account_count", nullable = false)
    var accountCount: Int = accountCount
        protected set
}
