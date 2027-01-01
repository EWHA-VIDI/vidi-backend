package com.vidi.domain.investigation.entity

import com.vidi.global.entity.BaseCreatedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table

/**
 * 조사관이 후보에 대해 관리자에게 보낸 의견. 같은 후보에 여러 번 보낼 수 있다.
 */
@Entity
@Table(name = "candidate_feedback")
class CandidateFeedback(
    investigatorId: Long,
    clusterId: Long,
    content: String,
) : BaseCreatedEntity() {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "feedback_id")
    var id: Long = 0L
        protected set

    @Column(name = "investigator_id", nullable = false)
    var investigatorId: Long = investigatorId
        protected set

    @Column(name = "cluster_id", nullable = false)
    var clusterId: Long = clusterId
        protected set

    @Column(name = "content", nullable = false, columnDefinition = "TEXT")
    var content: String = content
        protected set
}
