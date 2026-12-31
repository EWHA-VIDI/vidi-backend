package com.vidi.domain.investigation.controller.docs

import com.vidi.domain.investigation.dto.FeedbackResponse
import com.vidi.global.response.MAX_PAGE_NUMBER
import com.vidi.global.response.PageResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min

private const val MAX_PAGE_SIZE = 100L

interface FeedbackControllerDocs {
    @Operation(
        summary = "피드백 목록 조회",
        description = """
## 요청
관리자만 호출할 수 있습니다. candidateId를 생략하면 모든 후보의 피드백을 조회합니다.
탐지 후보 상세의 피드백 카드는 candidateId와 size=3으로 호출합니다.

## 성공 시
최근에 받은 순으로 반환합니다. 조건에 맞는 피드백이 없으면 content가 빈 배열입니다.
조사관의 판단 결과와 판단 근거는 포함하지 않습니다.

## 오류
- 400 INVALID_INPUT — candidateId, page, size 값이 올바르지 않습니다. size는 1~100입니다.
- 401 UNAUTHORIZED — 인증 토큰이 없습니다.
- 403 FORBIDDEN — 관리자가 아닙니다.
""",
    )
    fun getFeedbacks(
        @Parameter(description = "이 후보의 피드백만 조회. 생략하면 전체", example = "12")
        candidateId: Long?,
        @Parameter(description = "페이지 번호. 0부터 시작")
        @Min(0, message = "페이지 번호는 0 이상이어야 합니다.")
        @Max(MAX_PAGE_NUMBER, message = "페이지 번호는 1000000 이하여야 합니다.")
        page: Int,
        @Parameter(description = "페이지 크기. 최대 100")
        @Min(1, message = "페이지 크기는 1 이상이어야 합니다.")
        @Max(MAX_PAGE_SIZE, message = "페이지 크기는 100 이하여야 합니다.")
        size: Int,
    ): PageResponse<FeedbackResponse>
}
