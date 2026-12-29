package com.vidi.domain.investigation.repository

import com.vidi.domain.investigation.entity.CandidateInvestigation
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import java.time.Instant

interface CandidateInvestigationRepository : JpaRepository<CandidateInvestigation, Long> {
    /**
     * 전달된 후보를 전달일 최신순으로 읽는다. 전달된 후보는 모든 조사관에게 공개되고, 조사 여부만 본인 기준으로 센다.
     *
     * 정렬(전달일)과 필터(조사 여부)를 페이지 단위로 적용하려고 review 테이블을 ID로 함께 조회한다.
     */
    @Query(
        value = """
            select new com.vidi.domain.investigation.repository.ForwardedCandidate(
                r.clusterId,
                r.processedAt,
                case when exists (
                    select 1 from CandidateInvestigation i
                    where i.reviewId = r.id and i.investigatorId = :investigatorId and i.result is not null
                ) then true else false end
            )
            from CandidateReview r
            where r.status = com.vidi.domain.review.entity.CandidateReviewStatus.FORWARD
              and (:investigated is null or :investigated = case when exists (
                    select 1 from CandidateInvestigation i
                    where i.reviewId = r.id and i.investigatorId = :investigatorId and i.result is not null
                ) then true else false end)
            order by r.processedAt desc, r.clusterId desc
        """,
        countQuery = """
            select count(r)
            from CandidateReview r
            where r.status = com.vidi.domain.review.entity.CandidateReviewStatus.FORWARD
              and (:investigated is null or :investigated = case when exists (
                    select 1 from CandidateInvestigation i
                    where i.reviewId = r.id and i.investigatorId = :investigatorId and i.result is not null
                ) then true else false end)
        """,
    )
    fun findForwardedCandidates(
        investigatorId: Long,
        investigated: Boolean?,
        pageable: Pageable,
    ): Page<ForwardedCandidate>

    fun findByInvestigatorIdAndReviewIdAndResultIsNotNull(
        investigatorId: Long,
        reviewId: Long,
    ): CandidateInvestigation?

    /**
     * 조사 결과를 한 문장으로 추가하거나 덮어쓴다. 같은 행의 피드백은 건드리지 않는다.
     *
     * 조회한 뒤 저장하면 첫 저장 요청이 동시에 두 번 올 때 하나가 유니크 제약에 걸려 실패한다.
     * Auditing을 거치지 않으므로 시각을 직접 받는다.
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(
        value = """
            insert into candidate_investigation
                (investigator_id, review_id, result, reason, created_at, updated_at)
            values (:investigatorId, :reviewId, :result, :reason, :savedAt, :savedAt) as new
            on duplicate key update result = new.result, reason = new.reason, updated_at = new.updated_at
        """,
        nativeQuery = true,
    )
    fun upsertResult(
        investigatorId: Long,
        reviewId: Long,
        result: String,
        reason: String,
        savedAt: Instant,
    )
}
