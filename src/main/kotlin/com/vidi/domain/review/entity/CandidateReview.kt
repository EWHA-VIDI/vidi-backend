package com.vidi.domain.review.entity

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
import java.time.Instant

/**
 * 관리자의 후보 1차 검토. 후보 하나에 검토는 하나만 있다.
 */
@Entity
@Table(name = "candidate_review")
class CandidateReview(
    clusterId: Long,
    processorId: Long? = null,
    reason: String? = null,
    status: CandidateReviewStatus = CandidateReviewStatus.PENDING,
    processedAt: Instant? = null,
) : BaseTimeEntity() {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "review_id")
    var id: Long = 0L
        protected set

    @Column(name = "cluster_id", nullable = false, unique = true)
    var clusterId: Long = clusterId
        protected set

    @Column(name = "processor_id")
    var processorId: Long? = processorId
        protected set

    @Column(name = "reason", columnDefinition = "TEXT")
    var reason: String? = reason
        protected set

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "status", nullable = false, length = 20)
    var status: CandidateReviewStatus = status
        protected set

    @JdbcTypeCode(SqlTypes.TIMESTAMP)
    @Column(name = "processed_at")
    var processedAt: Instant? = processedAt
        protected set

    /** 1차 검토를 마친다. 처리한 검토는 다시 바꾸지 않는다. */
    fun process(
        status: CandidateReviewStatus,
        processorId: Long,
        reason: String,
        at: Instant,
    ) {
        check(this.status == CandidateReviewStatus.PENDING) { "이미 처리한 검토다: $id" }
        this.status = status
        this.processorId = processorId
        this.reason = reason
        processedAt = at
    }
}
