package com.vidi.domain.analysis.service

import com.vidi.domain.analysis.dto.EvidenceComment
import com.vidi.domain.analysis.entity.ClusterMember
import com.vidi.domain.analysis.entity.ClusterMemberExpression
import com.vidi.domain.analysis.entity.SuspectCluster
import com.vidi.domain.analysis.repository.ClusterMemberExpressionRepository
import com.vidi.domain.analysis.repository.ClusterMemberRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class ClusterCommentCommandService(
    private val clusterMemberRepository: ClusterMemberRepository,
    private val clusterMemberExpressionRepository: ClusterMemberExpressionRepository,
) {
    /** 군집 댓글과 댓글별 공통 표현 위치를 저장한다. */
    @Transactional
    fun saveComments(
        cluster: SuspectCluster,
        comments: List<EvidenceComment>,
    ) {
        val members =
            clusterMemberRepository.saveAll(
                comments.map {
                    ClusterMember(
                        cluster = cluster,
                        commentId = it.commentId,
                        similarity = it.similarity,
                        accountLabel = it.accountLabel,
                        videoLabel = it.videoLabel,
                        minutesAfterUpload = it.minutesAfterUpload,
                        content = it.text,
                    )
                },
            )
        clusterMemberExpressionRepository.saveAll(
            members.zip(comments).flatMap { (member, comment) ->
                comment.commonExpressions.map { ClusterMemberExpression(member, it.start, it.end) }
            },
        )
    }
}
