package com.vidi.domain.review.repository

import com.vidi.domain.review.entity.CandidateReview
import com.vidi.domain.review.entity.CandidateReviewStatus
import jakarta.persistence.LockModeType
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import java.time.Instant

interface CandidateReviewRepository : JpaRepository<CandidateReview, Long> {
    fun findFirstByClusterIdAndStatusOrderByIdDesc(
        clusterId: Long,
        status: CandidateReviewStatus,
    ): CandidateReview?

    fun findAllByClusterIdInAndStatus(
        clusterIds: Collection<Long>,
        status: CandidateReviewStatus,
    ): List<CandidateReview>

    fun findByClusterId(clusterId: Long): CandidateReview?

    fun findAllByClusterIdIn(clusterIds: Collection<Long>): List<CandidateReview>

    /** 동시에 들어온 검토 요청이 앞선 처리 결과를 보도록 행을 잠그고 읽는다. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from CandidateReview r where r.clusterId = :clusterId")
    fun findByClusterIdForUpdate(clusterId: Long): CandidateReview?

    /** 처리한 검토를 최근 검토 순으로 읽는다. 기간은 from 이상 until 미만이다. */
    @Query(
        """
            select r
            from CandidateReview r
            where r.status <> com.vidi.domain.review.entity.CandidateReviewStatus.PENDING
              and (:status is null or r.status = :status)
              and (:from is null or r.processedAt >= :from)
              and (:until is null or r.processedAt < :until)
            order by r.processedAt desc, r.id desc
        """,
    )
    fun findProcessed(
        status: CandidateReviewStatus?,
        from: Instant?,
        until: Instant?,
        pageable: Pageable,
    ): Page<CandidateReview>
}
