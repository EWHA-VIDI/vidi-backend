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
 * 군집에서 찾은 법령 관련 표현 유형. 위법 여부를 판정하지 않는 참고 정보다.
 */
@Entity
@Table(name = "cluster_law_match")
class ClusterLawMatch(
    cluster: SuspectCluster,
    expressionType: String,
    commentCount: Int,
) {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "law_match_id")
    var id: Long = 0L
        protected set

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cluster_id", nullable = false)
    var cluster: SuspectCluster = cluster
        protected set

    @Column(name = "expression_type", nullable = false, length = 50)
    var expressionType: String = expressionType
        protected set

    @Column(name = "comment_count", nullable = false)
    var commentCount: Int = commentCount
        protected set
}
