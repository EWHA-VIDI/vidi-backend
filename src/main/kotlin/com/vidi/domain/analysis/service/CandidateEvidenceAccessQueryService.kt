package com.vidi.domain.analysis.service

import com.vidi.domain.analysis.entity.AnalysisRunStatus
import com.vidi.domain.analysis.entity.SuspectCluster
import com.vidi.domain.member.service.MemberQueryService
import com.vidi.domain.product.service.ProductQueryService
import com.vidi.domain.review.service.ReviewQueryService
import com.vidi.global.error.BusinessException
import com.vidi.global.error.ErrorCode
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/** 증거를 조회하는 사람. */
data class EvidenceViewer(
    val memberId: Long,
    val isAdmin: Boolean,
)

/** 열람이 허용된 후보와 증거 화면 위에 표시할 이름. */
data class ViewableCandidate(
    val cluster: SuspectCluster,
    val productName: String,
    val viewerName: String,
)

/** 증거를 볼 수 있는 후보인지 확인한다. 조사관은 전달된 후보만, 관리자는 적재가 끝난 실행의 모든 후보를 볼 수 있다. */
@Service
@Transactional(readOnly = true)
class CandidateEvidenceAccessQueryService(
    private val clusterQueryService: ClusterQueryService,
    private val reviewQueryService: ReviewQueryService,
    private val productQueryService: ProductQueryService,
    private val memberQueryService: MemberQueryService,
) {
    fun getViewable(
        viewer: EvidenceViewer,
        candidateId: Long,
    ): ViewableCandidate {
        if (!viewer.isAdmin) reviewQueryService.getForwarded(candidateId)
        val cluster = clusterQueryService.getCluster(candidateId)
        if (cluster.analysisRun.status != AnalysisRunStatus.DONE) {
            throw BusinessException(ErrorCode.NOT_FOUND, message = "candidate $candidateId not published")
        }
        return ViewableCandidate(
            cluster = cluster,
            productName = productQueryService.getNames(listOf(cluster.productId)).getValue(cluster.productId),
            viewerName = memberQueryService.getName(viewer.memberId),
        )
    }
}
