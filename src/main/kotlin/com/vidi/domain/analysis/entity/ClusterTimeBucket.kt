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
 * 업로드 후 1시간 단위의 군집 댓글 수. 댓글이 없는 구간은 저장하지 않는다.
 */
@Entity
@Table(name = "cluster_time_bucket")
class ClusterTimeBucket(
    cluster: SuspectCluster,
    fromHour: Int,
    commentCount: Int,
) {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "time_bucket_id")
    var id: Long = 0L
        protected set

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cluster_id", nullable = false)
    var cluster: SuspectCluster = cluster
        protected set

    @Column(name = "from_hour", nullable = false)
    var fromHour: Int = fromHour
        protected set

    @Column(name = "comment_count", nullable = false)
    var commentCount: Int = commentCount
        protected set
}
