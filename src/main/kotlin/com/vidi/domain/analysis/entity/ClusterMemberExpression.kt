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
 * 다른 계정 댓글에도 똑같이 나온 표현의 위치. 군집 댓글 content의 UTF-16 인덱스이고 endIndex 글자는 포함하지 않는다.
 */
@Entity
@Table(name = "cluster_member_expression")
class ClusterMemberExpression(
    clusterMember: ClusterMember,
    startIndex: Int,
    endIndex: Int,
) {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "member_expression_id")
    var id: Long = 0L
        protected set

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cluster_member_id", nullable = false)
    var clusterMember: ClusterMember = clusterMember
        protected set

    @Column(name = "start_index", nullable = false)
    var startIndex: Int = startIndex
        protected set

    @Column(name = "end_index", nullable = false)
    var endIndex: Int = endIndex
        protected set
}
