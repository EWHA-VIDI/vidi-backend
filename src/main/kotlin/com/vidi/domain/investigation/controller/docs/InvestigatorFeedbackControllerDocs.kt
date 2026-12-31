package com.vidi.domain.investigation.controller.docs

import com.vidi.domain.investigation.dto.FeedbackCreateRequest
import com.vidi.domain.investigation.dto.FeedbackCreateResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter

interface InvestigatorFeedbackControllerDocs {
    @Operation(
        summary = "피드백 등록",
        description = """
## 요청
조사관만 호출할 수 있습니다. 전달받은 후보에 대해 관리자에게 보낼 의견을 JSON으로 보냅니다.
content는 최대 1000자이며 공백만 입력할 수 없습니다. 작성자는 토큰의 사용자로 정합니다.

## 성공 시
201을 반환합니다. 201을 받은 뒤에만 입력란을 비웁니다.
조사 결과와 별도로 저장하며, 같은 후보에 다시 보내면 덮어쓰지 않고 새 피드백으로 쌓입니다.

## 오류
- 400 INVALID_INPUT — content가 없거나 공백뿐이거나 1000자를 넘었습니다.
- 401 UNAUTHORIZED — 인증 토큰이 없습니다.
- 403 FORBIDDEN — 조사관이 아닙니다.
- 404 NOT_FOUND — 없는 후보이거나 전달되지 않은 후보입니다. 둘을 구분하지 않습니다.
""",
    )
    fun createFeedback(
        @Parameter(hidden = true)
        memberId: String,
        @Parameter(description = "후보 ID이자 군집 번호", example = "12")
        candidateId: Long,
        request: FeedbackCreateRequest,
    ): FeedbackCreateResponse
}
