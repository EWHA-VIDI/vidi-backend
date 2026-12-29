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
 * 법령 관련 표현이 실제로 나온 부분과 그 댓글.
 */
@Entity
@Table(name = "cluster_law_expression")
class ClusterLawExpression(
    lawMatch: ClusterLawMatch,
    commentId: String,
    content: String,
) {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "law_expression_id")
    var id: Long = 0L
        protected set

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "law_match_id", nullable = false)
    var lawMatch: ClusterLawMatch = lawMatch
        protected set

    @Column(name = "comment_id", nullable = false, length = 67)
    var commentId: String = commentId
        protected set

    @Column(name = "content", nullable = false, columnDefinition = "TEXT")
    var content: String = content
        protected set
}
