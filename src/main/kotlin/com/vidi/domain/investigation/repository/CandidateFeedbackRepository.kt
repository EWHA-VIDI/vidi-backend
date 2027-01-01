package com.vidi.domain.investigation.repository

import com.vidi.domain.investigation.entity.CandidateFeedback
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query

interface CandidateFeedbackRepository : JpaRepository<CandidateFeedback, Long> {
    /** 최근에 받은 순으로 읽는다. clusterId가 null이면 모든 후보의 피드백이다. */
    @Query(
        """
            select f
            from CandidateFeedback f
            where :clusterId is null or f.clusterId = :clusterId
            order by f.createdAt desc, f.id desc
        """,
    )
    fun findLatest(
        clusterId: Long?,
        pageable: Pageable,
    ): Page<CandidateFeedback>
}
