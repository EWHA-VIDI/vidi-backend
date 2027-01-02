package com.vidi.domain.analysis.dto

import io.swagger.v3.oas.annotations.media.Schema

data class RelatedLawsResponse(
    @field:Schema(description = "이 군집에서 찾은 표현. 댓글 수 내림차순, 없으면 빈 배열")
    val matches: List<LawMatchResponse>,
    @field:Schema(description = "모든 후보에 공통으로 표시하는 법령과 심사지침")
    val commonLaws: List<CommonLawResponse>,
)

data class LawMatchResponse(
    @field:Schema(description = "표현 유형", example = "의약품 오인 표현")
    val type: String,
    @field:Schema(description = "이 유형 표현이 나온 댓글 수", example = "9")
    val count: Int,
    val law: LawResponse,
    @field:Schema(description = "실제 표현. 먼저 달린 댓글부터 서로 다른 표현 최대 5개")
    val expressions: List<LawExpressionResponse>,
)

data class LawExpressionResponse(
    @field:Schema(description = "댓글에서 일치한 부분", example = "트러블이 싹 치료됐어요")
    val text: String,
    @field:Schema(description = "표현이 나온 댓글 가명 ID")
    val commentId: String,
)

data class CommonLawResponse(
    @field:Schema(description = "무엇에 관한 조항인지 알려 주는 짧은 제목", example = "경제적 이해관계 공개")
    val title: String,
    @field:Schema(description = "법령명", example = "추천ㆍ보증 등에 관한 표시ㆍ광고 심사지침")
    val name: String,
    @field:Schema(description = "조항", example = "Ⅳ. 일반원칙 제2호")
    val article: String,
    @field:Schema(description = "조항 요약")
    val summary: String,
    @field:Schema(description = "국가법령정보센터 원문 링크")
    val url: String,
)

data class LawResponse(
    @field:Schema(description = "법령명", example = "화장품법")
    val name: String,
    @field:Schema(description = "조항", example = "제13조 제1항 제1호")
    val article: String,
    @field:Schema(description = "조항 요약", example = "의약품으로 잘못 인식할 우려가 있는 표시ㆍ광고 금지")
    val summary: String,
    @field:Schema(description = "국가법령정보센터 원문 링크", example = "https://www.law.go.kr/법령/화장품법/제13조")
    val url: String,
)
