package com.vidi.domain.analysis.dto

import io.swagger.v3.oas.annotations.media.Schema

data class ClusterGraphResponse(
    @field:Schema(description = "계정 수 내림차순 상위 6개 영상")
    val videos: List<GraphVideoResponse>,
    @field:Schema(description = "videos에 넣지 않은 나머지 영상 수", example = "3")
    val moreVideoCount: Int,
)

data class GraphVideoResponse(
    @field:Schema(description = "화면 표시용 라벨", example = "V1")
    val label: String,
    @field:Schema(description = "유튜브 영상 ID", example = "dQw4w9WgXcQ")
    val videoId: String,
    val title: String,
    @field:Schema(description = "이 군집에서 해당 영상에 댓글을 단 계정 수", example = "4")
    val accountCount: Int,
)
