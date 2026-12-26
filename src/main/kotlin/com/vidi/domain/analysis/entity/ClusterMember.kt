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
 * 군집에 속한 댓글.
 */
@Entity
@Table(name = "cluster_member")
class ClusterMember(
    cluster: SuspectCluster,
    commentId: String,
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
}
