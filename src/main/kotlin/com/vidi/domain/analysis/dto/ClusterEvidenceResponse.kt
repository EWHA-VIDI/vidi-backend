package com.vidi.domain.analysis.dto

/** 후보 상세에 넣는 신호별 점수·근거와 관계 그래프. */
data class ClusterEvidenceResponse(
    val signals: ClusterSignalsResponse,
    val graph: ClusterGraphResponse,
)
