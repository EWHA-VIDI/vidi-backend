package com.vidi.domain.review.controller.docs

import com.vidi.domain.review.dto.ReviewDecision
import com.vidi.domain.review.dto.ReviewHistoryResponse
import com.vidi.domain.review.dto.ReviewProcessRequest
import com.vidi.domain.review.dto.ReviewProcessResponse
import com.vidi.global.response.MAX_PAGE_NUMBER
import com.vidi.global.response.PageResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import jakarta.validation.Valid
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import java.time.LocalDate

private const val MAX_PAGE_SIZE = 100L

interface ReviewControllerDocs {
    @Operation(
        summary = "1차 검토 처리",
        description = """
## 요청
관리자가 검토 대기 후보를 조사관에게 전달하거나 제외합니다. 검토 의견은 필수이고 최대 1000자입니다.

| decision | 결과 |
| --- | --- |
| FORWARD | 모든 조사관에게 공개하고, 검토 의견을 관리자 메모로 보여줍니다. |
| EXCLUDE | 조사관에게 공개하지 않습니다. |

## 성공 시
후보는 읽기 전용이 되고 검토 이력에 기록됩니다. 되돌릴 수 없습니다.

## 오류
- 400 INVALID_INPUT — 검토 결과나 의견이 없거나 형식이 올바르지 않습니다. errors에서 필드별 사유를 확인합니다.
- 401 UNAUTHORIZED — 인증 토큰이 없습니다.
- 403 FORBIDDEN — 관리자가 아닙니다.
- 404 NOT_FOUND — 없는 후보이거나 아직 공개되지 않은 실행의 후보입니다.
- 409 CANDIDATE_ALREADY_REVIEWED — 이미 처리된 후보입니다. 기존 결정을 유지하므로 상세를 다시 조회합니다.
""",
    )
    fun processReview(
        @Parameter(hidden = true)
        memberId: String,
        @Parameter(description = "후보 ID이자 군집 번호", example = "15")
        candidateId: Long,
        @Valid
        request: ReviewProcessRequest,
    ): ReviewProcessResponse

    @Operation(
        summary = "검토 이력 목록 조회",
        description = """
## 요청
관리자만 호출할 수 있습니다. 전체 탭은 decision을 생략합니다.
from과 to는 한국 날짜이고 두 날짜를 모두 포함합니다. 하나만 보내도 됩니다.

## 성공 시
처리한 후보를 최근 검토 순으로 반환합니다. 행을 누르면 candidateId로 탐지 후보 상세를 엽니다.

## 오류
- 400 INVALID_INPUT — decision, 날짜, page, size 값이 올바르지 않거나 from이 to보다 늦습니다.
- 401 UNAUTHORIZED — 인증 토큰이 없습니다.
- 403 FORBIDDEN — 관리자가 아닙니다.
""",
    )
    fun getReviews(
        @Parameter(description = "1차 결과 탭. FORWARD(전달), EXCLUDE(제외). 생략하면 전체")
        decision: ReviewDecision?,
        @Parameter(description = "검토일 시작(yyyy-MM-dd)", example = "2026-11-01")
        from: LocalDate?,
        @Parameter(description = "검토일 끝(yyyy-MM-dd)", example = "2026-11-30")
        to: LocalDate?,
        @Parameter(description = "페이지 번호. 0부터 시작")
        @Min(0, message = "페이지 번호는 0 이상이어야 합니다.")
        @Max(MAX_PAGE_NUMBER, message = "페이지 번호는 1000000 이하여야 합니다.")
        page: Int,
        @Parameter(description = "페이지 크기. 최대 100")
        @Min(1, message = "페이지 크기는 1 이상이어야 합니다.")
        @Max(MAX_PAGE_SIZE, message = "페이지 크기는 100 이하여야 합니다.")
        size: Int,
    ): PageResponse<ReviewHistoryResponse>
}
