package com.vidi.domain.analysis.dto

import io.swagger.v3.oas.annotations.media.Schema

data class ClusterSignalsResponse(
    @field:Schema(description = "계정 신호")
    val account: SignalResponse,
    @field:Schema(description = "문장 신호")
    val sentence: SignalResponse,
    @field:Schema(description = "시간 신호")
    val time: SignalResponse,
)

data class SignalResponse(
    @field:Schema(description = "신호 점수(0~100). 적재된 신호값이 없으면 null", example = "81")
    val score: Int?,
    @field:Schema(description = "수치 근거 문장", example = "[\"업로드 후 30분 내 제품 언급 15건\"]")
    val evidences: List<String>,
)
