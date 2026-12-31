package com.vidi.domain.analysis.repository

import com.vidi.domain.analysis.entity.AnalysisRunStatus
import com.vidi.domain.analysis.entity.SuspectCluster
import com.vidi.domain.review.entity.CandidateReviewStatus
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.EntityGraph
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query

interface SuspectClusterRepository : JpaRepository<SuspectCluster, Long> {
    fun findAllByProductId(productId: Long): List<SuspectCluster>

    /**
     * 적재가 끝난 실행의 후보를 점수 높은 순으로 읽는다. 점수가 같으면 최근에 탐지한 후보가 먼저다.
     *
     * 검토 상태 필터를 페이지 단위로 적용하려고 review 테이블을 ID로 함께 조회한다.
     */
    @EntityGraph(attributePaths = ["analysisRun"])
    @Query(
        """
            select c
            from SuspectCluster c
            join CandidateReview r on r.clusterId = c.id
            where c.analysisRun.status = com.vidi.domain.analysis.entity.AnalysisRunStatus.DONE
              and (:reviewStatus is null or r.status = :reviewStatus)
            order by c.suspicionScore desc, c.analysisRun.finishedAt desc, c.id desc
        """,
    )
    fun findPublished(
        reviewStatus: CandidateReviewStatus?,
        pageable: Pageable,
    ): Page<SuspectCluster>

    @EntityGraph(attributePaths = ["analysisRun"])
    fun findByIdAndAnalysisRunStatus(
        id: Long,
        status: AnalysisRunStatus,
    ): SuspectCluster?

    fun findAllByProductIdAndAnalysisRunStatusOrderById(
        productId: Long,
        status: AnalysisRunStatus,
    ): List<SuspectCluster>
}
