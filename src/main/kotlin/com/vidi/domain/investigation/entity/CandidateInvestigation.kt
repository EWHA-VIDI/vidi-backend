package com.vidi.domain.investigation.entity

import com.vidi.global.entity.BaseTimeEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes

/**
 * 조사관의 후보 조사 결과와 피드백.
 */
@Entity
@Table(name = "candidate_investigation")
class CandidateInvestigation(
    investigatorId: Long,
    reviewId: Long,
    feedback: String? = null,
    result: InvestigationResult? = null,
    reason: String? = null,
) : BaseTimeEntity() {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "investigation_id")
    var id: Long = 0L
        protected set

    @Column(name = "investigator_id", nullable = false)
    var investigatorId: Long = investigatorId
        protected set

    @Column(name = "review_id", nullable = false)
    var reviewId: Long = reviewId
        protected set

    @Column(name = "feedback", columnDefinition = "TEXT")
    var feedback: String? = feedback
        protected set

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "result", length = 20)
    var result: InvestigationResult? = result
        protected set

    @Column(name = "reason", columnDefinition = "TEXT")
    var reason: String? = reason
        protected set
}
