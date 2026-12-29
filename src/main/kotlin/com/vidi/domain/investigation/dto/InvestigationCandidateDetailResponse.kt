package com.vidi.domain.investigation.dto

import com.vidi.domain.analysis.dto.ClusterGraphResponse
import com.vidi.domain.analysis.dto.ClusterSignalsResponse
import com.vidi.domain.investigation.entity.CandidateInvestigation
import com.vidi.domain.investigation.entity.InvestigationResult
import io.swagger.v3.oas.annotations.media.Schema
import java.time.Instant

data class InvestigationCandidateDetailResponse(
    @field:Schema(description = "후보 ID이자 군집 번호", example = "12")
    val candidateId: Long,
    @field:Schema(description = "대표 제품 ID", example = "3")
    val productId: Long,
    val productName: String,
    @field:Schema(description = "탐지 점수(0~100)", example = "92")
    val score: Int,
    @field:Schema(description = "전달 일시")
    val forwardedAt: Instant,
    @field:Schema(description = "전달한 관리자 이름", example = "서지안")
    val forwardedBy: String,
    @field:Schema(description = "관리자가 1차 검토에서 남긴 의견", example = "계정 반복 패턴이 뚜렷함. 시간 신호 확인 요망")
    val adminMemo: String,
    @field:Schema(description = "같은 제품의 다른 후보. 전달된 후보만 넣는다")
    val sameProductClusters: List<SameProductClusterResponse>,
    val signals: ClusterSignalsResponse,
    val graph: ClusterGraphResponse,
    @field:Schema(description = "본인 조사 결과. 저장 전이면 null")
    val investigation: MyInvestigationResponse?,
)

data class SameProductClusterResponse(
    val candidateId: Long,
)

data class MyInvestigationResponse(
    val result: InvestigationResult,
    @field:Schema(description = "판단 근거", example = "같은 문장 틀이 계정 6개에서 2시간 안에 반복됨")
    val reason: String,
    @field:Schema(description = "마지막 저장 일시")
    val savedAt: Instant,
) {
    companion object {
        /** 결과를 저장하기 전이면 null이다. */
        fun from(investigation: CandidateInvestigation): MyInvestigationResponse? =
            investigation.result?.let { result ->
                MyInvestigationResponse(result, investigation.reason.orEmpty(), investigation.updatedAt)
            }
    }
}
