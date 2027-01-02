package com.vidi.domain.analysis.service

import com.vidi.domain.analysis.dto.LawExpressionResponse
import com.vidi.domain.analysis.dto.LawMatchResponse
import com.vidi.domain.analysis.dto.RelatedLawsResponse
import com.vidi.domain.analysis.repository.ClusterMemberRepository
import com.vidi.domain.youtube.entity.Comment
import com.vidi.domain.youtube.service.CommentQueryService
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/** 군집 댓글의 관련 표현과 참고 조항. 위법 여부를 판정하지 않고 탐지 점수에도 쓰지 않는다. */
@Service
@Transactional(readOnly = true)
class RelatedLawQueryService(
    private val accessQueryService: CandidateEvidenceAccessQueryService,
    private val clusterMemberRepository: ClusterMemberRepository,
    private val commentQueryService: CommentQueryService,
    private val relatedLawTable: RelatedLawTable,
) {
    fun getRelatedLaws(
        viewer: EvidenceViewer,
        candidateId: Long,
    ): RelatedLawsResponse {
        accessQueryService.getViewable(viewer, candidateId)
        val commentIds = clusterMemberRepository.findAllByClusterId(candidateId).map { it.commentId }
        val comments =
            commentQueryService
                .getCommentsWithVideo(commentIds)
                .sortedWith(compareBy<Comment> { it.publishedAt }.thenBy { it.commentId })
        val laws = relatedLawTable.laws
        return RelatedLawsResponse(
            matches = laws.rules.mapNotNull { match(it, comments) }.sortedByDescending { it.count },
            commonLaws = laws.commonLaws,
        )
    }

    private fun match(
        rule: RelatedLawRule,
        comments: List<Comment>,
    ): LawMatchResponse? {
        val expressions =
            comments.mapNotNull { comment ->
                rule.find(comment.content)?.let { LawExpressionResponse(it, comment.commentId) }
            }
        if (expressions.isEmpty()) return null
        return LawMatchResponse(
            type = rule.type,
            count = expressions.size,
            law = rule.law,
            expressions = expressions.distinctBy { it.text }.take(MAX_EXPRESSIONS),
        )
    }

    private companion object {
        const val MAX_EXPRESSIONS = 5
    }
}
