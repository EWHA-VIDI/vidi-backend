package com.vidi.domain.analysis.controller.docs

import com.vidi.domain.analysis.dto.CandidateSummaryResponse
import com.vidi.domain.review.dto.ReviewStatus
import com.vidi.global.response.MAX_PAGE_NUMBER
import com.vidi.global.response.PageResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min

private const val MAX_PAGE_SIZE = 100L

interface CandidateControllerDocs {
    @Operation(
        summary = "탐지 후보 목록 조회",
        description = """
## 요청
관리자만 호출할 수 있습니다. 전체 탭은 status를 생략합니다.

| status | 탭 |
| --- | --- |
| PENDING | 검토 대기 |
| FORWARDED | 전달 |
| EXCLUDED | 제외 |

## 성공 시
점수가 높은 순으로 반환하고, 점수가 같으면 최근에 탐지한 후보가 먼저입니다.
적재 중이거나 실패한 실행의 후보는 포함하지 않습니다. 후보가 없으면 content가 빈 배열입니다.

## 오류
- 400 INVALID_INPUT — status, page, size 값이 올바르지 않습니다. page는 0~1000000, size는 1~100입니다.
- 401 UNAUTHORIZED — 인증 토큰이 없습니다.
- 403 FORBIDDEN — 관리자가 아닙니다.
""",
    )
    fun getCandidates(
        @Parameter(description = "검토 상태 탭. 생략하면 전체")
        status: ReviewStatus?,
        @Parameter(description = "페이지 번호. 0부터 시작")
        @Min(0, message = "페이지 번호는 0 이상이어야 합니다.")
        @Max(MAX_PAGE_NUMBER, message = "페이지 번호는 1000000 이하여야 합니다.")
        page: Int,
        @Parameter(description = "페이지 크기. 최대 100")
        @Min(1, message = "페이지 크기는 1 이상이어야 합니다.")
        @Max(MAX_PAGE_SIZE, message = "페이지 크기는 100 이하여야 합니다.")
        size: Int,
    ): PageResponse<CandidateSummaryResponse>
}
