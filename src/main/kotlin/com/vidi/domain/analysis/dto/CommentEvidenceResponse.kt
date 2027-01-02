package com.vidi.domain.analysis.dto

import io.swagger.v3.oas.annotations.media.Schema

data class CommentEvidenceResponse(
    @field:Schema(description = "후보 ID이자 군집 번호", example = "12")
    val candidateId: Long,
    val productName: String,
    @field:Schema(description = "열람자 이름. 워터마크에 쓴다", example = "김조사")
    val viewerName: String,
    @field:Schema(description = "업로드 후 경과 시간 오름차순")
    val content: List<CommentEvidenceItemResponse>,
    val page: Int,
    val size: Int,
    val hasNext: Boolean,
)

data class CommentEvidenceItemResponse(
    @field:Schema(description = "댓글 가명 ID")
    val commentId: String,
    @field:Schema(description = "군집 안에서만 쓰는 익명 계정 라벨. 작성자 정보가 없으면 null", example = "계정 A")
    val accountLabel: String?,
    @field:Schema(description = "관계 그래프와 같은 영상 라벨", example = "V1")
    val videoLabel: String,
    @field:Schema(description = "영상 업로드 후 경과 시간(분)", example = "27")
    val minutesAfterUpload: Long,
    @field:Schema(description = "가장 비슷한 다른 계정 댓글과의 유사도(0~1). 탐지기 값이 적재되기 전에는 null", example = "0.86")
    val similarity: Double?,
    @field:Schema(description = "댓글 원문")
    val text: String,
    @field:Schema(description = "다른 계정 댓글에도 똑같이 나온 표현의 위치. 앞에서부터 순서대로, 없으면 빈 배열")
    val commonExpressions: List<TextRangeResponse>,
    @field:Schema(description = "관련 법령이 있는 표현의 위치. 앞에서부터 순서대로 겹치지 않게, 없으면 빈 배열")
    val lawExpressions: List<LawExpressionRangeResponse>,
)

data class TextRangeResponse(
    @field:Schema(description = "시작 위치. text의 UTF-16 인덱스(JavaScript 문자열 인덱스)", example = "0")
    val start: Int,
    @field:Schema(description = "끝 위치(이 위치의 글자는 포함하지 않는다)", example = "11")
    val end: Int,
)

data class LawExpressionRangeResponse(
    @field:Schema(description = "시작 위치. text의 UTF-16 인덱스(JavaScript 문자열 인덱스)", example = "0")
    val start: Int,
    @field:Schema(description = "끝 위치(이 위치의 글자는 포함하지 않는다)", example = "12")
    val end: Int,
    @field:Schema(description = "표현 유형. 관련 법령 조회의 matches.type과 같은 값", example = "의약품 오인 표현")
    val type: String,
)
