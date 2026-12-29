package com.vidi.domain.analysis.dto

import io.swagger.v3.oas.annotations.media.Schema

data class AccountEvidenceResponse(
    @field:Schema(description = "후보 ID이자 군집 번호", example = "12")
    val candidateId: Long,
    val productName: String,
    @field:Schema(description = "열람자 이름. 워터마크에 쓴다", example = "김조사")
    val viewerName: String,
    @field:Schema(description = "댓글 수 내림차순. 작성자 정보가 없는 댓글은 세지 않는다")
    val content: List<AccountEvidenceItemResponse>,
    val page: Int,
    val size: Int,
    val hasNext: Boolean,
)

data class AccountEvidenceItemResponse(
    @field:Schema(description = "댓글 탭과 같은 익명 계정 라벨", example = "계정 A")
    val accountLabel: String,
    @field:Schema(description = "군집의 첫 댓글 시점에 채널을 만든 지 지난 일수. 수집하지 못했으면 null", example = "41")
    val accountAgeDays: Long?,
    @field:Schema(description = "이 군집에서 단 댓글 수", example = "5")
    val commentCount: Int,
    @field:Schema(description = "이 군집에서 댓글을 단 영상 수", example = "3")
    val videoCount: Int,
)
