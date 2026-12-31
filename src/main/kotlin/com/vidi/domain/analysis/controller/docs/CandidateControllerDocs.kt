package com.vidi.domain.analysis.controller.docs

import com.vidi.domain.analysis.dto.CandidateDetailResponse
import com.vidi.domain.analysis.dto.CandidateSummaryResponse
import com.vidi.domain.review.dto.ReviewStatus
import com.vidi.global.response.PageResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min

private const val MAX_PAGE_SIZE = 100L

// 구현 메서드에만 제약을 붙이면 Hibernate Validator가 거부하므로 파라미터 제약은 여기에 둔다.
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
- 400 INVALID_INPUT — status, page, size 값이 올바르지 않습니다. size는 1~100입니다.
- 401 UNAUTHORIZED — 인증 토큰이 없습니다.
- 403 FORBIDDEN — 관리자가 아닙니다.
""",
    )
    fun getCandidates(
        @Parameter(description = "검토 상태 탭. 생략하면 전체")
        status: ReviewStatus?,
        @Parameter(description = "페이지 번호. 0부터 시작")
        @Min(0, message = "페이지 번호는 0 이상이어야 합니다.")
        page: Int,
        @Parameter(description = "페이지 크기. 최대 100")
        @Min(1, message = "페이지 크기는 1 이상이어야 합니다.")
        @Max(MAX_PAGE_SIZE, message = "페이지 크기는 100 이하여야 합니다.")
        size: Int,
    ): PageResponse<CandidateSummaryResponse>

    @Operation(
        summary = "탐지 후보 상세 조회",
        description = """
## 요청
관리자만 호출할 수 있습니다. 탐지 후보, 검토 이력, 피드백 목록에서 모두 이 API로 상세를 엽니다.

## 성공 시
| reviewStatus | readOnly | review | 화면 |
| --- | --- | --- | --- |
| PENDING | false | null | 의견 입력란과 전달·제외 버튼 |
| FORWARDED, EXCLUDED | true | 검토 결과 | 검토 의견, 처리한 관리자, 검토일 |

graph.videos는 계정 수가 많은 순으로 최대 6개이고 나머지는 moreVideoCount로 알려줍니다.
신호값이 적재되지 않았으면 signals의 score는 null입니다.

## 오류
- 400 INVALID_INPUT — candidateId가 숫자가 아닙니다.
- 401 UNAUTHORIZED — 인증 토큰이 없습니다.
- 403 FORBIDDEN — 관리자가 아닙니다.
- 404 NOT_FOUND — 없는 후보이거나 아직 공개되지 않은 실행의 후보입니다.
""",
    )
    fun getCandidate(
        @Parameter(description = "후보 ID이자 군집 번호", example = "15")
        candidateId: Long,
    ): CandidateDetailResponse
}
