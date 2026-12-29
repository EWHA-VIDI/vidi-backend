package com.vidi.domain.analysis.controller

import com.vidi.domain.analysis.dto.AccountEvidenceResponse
import com.vidi.domain.analysis.dto.CommentEvidenceResponse
import com.vidi.domain.analysis.dto.RelatedLawsResponse
import com.vidi.domain.analysis.dto.TimelineEvidenceResponse
import com.vidi.domain.analysis.service.CandidateEvidenceQueryService
import com.vidi.domain.analysis.service.EvidenceViewer
import com.vidi.domain.analysis.service.RelatedLawQueryService
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import org.springframework.data.domain.PageRequest
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

private const val MAX_PAGE_SIZE = 100L
private const val NOT_FOUND_DESCRIPTION =
    "조사관은 전달된 후보만, 관리자는 적재가 끝난 모든 후보를 볼 수 있다. 볼 수 없는 후보와 없는 후보는 모두 NOT_FOUND로 응답한다."

@Tag(name = "증거 상세")
@RestController
@RequestMapping("/api/candidates/{candidateId}/evidence")
@PreAuthorize("hasAnyRole('ADMIN', 'INVESTIGATOR')")
class CandidateEvidenceController(
    private val evidenceQueryService: CandidateEvidenceQueryService,
    private val relatedLawQueryService: RelatedLawQueryService,
) {
    @GetMapping("/comments")
    @Operation(summary = "증거 댓글 조회", description = NOT_FOUND_DESCRIPTION)
    fun getComments(
        authentication: Authentication,
        @PathVariable candidateId: Long,
        @RequestParam(defaultValue = "0")
        @Min(0, message = "페이지 번호는 0 이상이어야 합니다.")
        page: Int,
        @RequestParam(defaultValue = "50")
        @Min(1, message = "페이지 크기는 1 이상이어야 합니다.")
        @Max(MAX_PAGE_SIZE, message = "페이지 크기는 100 이하여야 합니다.")
        size: Int,
    ): CommentEvidenceResponse {
        val pageable = PageRequest.of(page, size)
        return evidenceQueryService.getComments(authentication.toViewer(), candidateId, pageable)
    }

    @GetMapping("/timeline")
    @Operation(summary = "증거 시간 조회", description = NOT_FOUND_DESCRIPTION)
    fun getTimeline(
        authentication: Authentication,
        @PathVariable candidateId: Long,
    ): TimelineEvidenceResponse = evidenceQueryService.getTimeline(authentication.toViewer(), candidateId)

    @GetMapping("/accounts")
    @Operation(summary = "증거 계정 조회", description = NOT_FOUND_DESCRIPTION)
    fun getAccounts(
        authentication: Authentication,
        @PathVariable candidateId: Long,
        @RequestParam(defaultValue = "0")
        @Min(0, message = "페이지 번호는 0 이상이어야 합니다.")
        page: Int,
        @RequestParam(defaultValue = "50")
        @Min(1, message = "페이지 크기는 1 이상이어야 합니다.")
        @Max(MAX_PAGE_SIZE, message = "페이지 크기는 100 이하여야 합니다.")
        size: Int,
    ): AccountEvidenceResponse {
        val pageable = PageRequest.of(page, size)
        return evidenceQueryService.getAccounts(authentication.toViewer(), candidateId, pageable)
    }

    @GetMapping("/laws")
    @Operation(
        summary = "관련 법령 조회",
        description = "댓글의 관련 표현과 참고 조항이며 위법 여부를 판정하지 않는다. $NOT_FOUND_DESCRIPTION",
    )
    fun getRelatedLaws(
        authentication: Authentication,
        @PathVariable candidateId: Long,
    ): RelatedLawsResponse = relatedLawQueryService.getRelatedLaws(authentication.toViewer(), candidateId)

    private fun Authentication.toViewer() =
        EvidenceViewer(memberId = name.toLong(), isAdmin = authorities.any { it.authority == "ROLE_ADMIN" })
}
