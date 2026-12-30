package com.vidi.domain.analysis.controller

import com.vidi.domain.analysis.dto.AccountEvidenceResponse
import com.vidi.domain.analysis.dto.CommentEvidenceResponse
import com.vidi.domain.analysis.dto.TimelineEvidenceResponse
import com.vidi.domain.analysis.entity.EvidenceViewType
import com.vidi.domain.analysis.service.CandidateEvidenceQueryService
import com.vidi.domain.analysis.service.EvidenceViewLogCommandService
import com.vidi.domain.analysis.service.EvidenceViewer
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

/**
 * 증거를 읽은 뒤 열람 기록을 남긴다. 기록에 실패하면 증거도 내려주지 않는다.
 *
 * 페이지가 있는 탭은 첫 페이지를 요청할 때 남겨, 탭을 한 번 연 것을 한 건으로 센다.
 * 첫 페이지를 거치지 않고 다음 페이지로 바로 들어오면 최근 열람 기록이 없을 때 남긴다.
 */
@Tag(name = "증거 상세")
@RestController
@RequestMapping("/api/candidates/{candidateId}/evidence")
@PreAuthorize("hasAnyRole('ADMIN', 'INVESTIGATOR')")
class CandidateEvidenceController(
    private val evidenceQueryService: CandidateEvidenceQueryService,
    private val viewLogCommandService: EvidenceViewLogCommandService,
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
        val viewer = authentication.toViewer()
        val response = evidenceQueryService.getComments(viewer, candidateId, PageRequest.of(page, size))
        viewLogCommandService.recordPage(viewer.memberId, candidateId, EvidenceViewType.COMMENTS, page)
        return response
    }

    @GetMapping("/timeline")
    @Operation(summary = "증거 시간 조회", description = NOT_FOUND_DESCRIPTION)
    fun getTimeline(
        authentication: Authentication,
        @PathVariable candidateId: Long,
    ): TimelineEvidenceResponse {
        val viewer = authentication.toViewer()
        val response = evidenceQueryService.getTimeline(viewer, candidateId)
        viewLogCommandService.record(viewer.memberId, candidateId, EvidenceViewType.TIMELINE)
        return response
    }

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
        val viewer = authentication.toViewer()
        val response = evidenceQueryService.getAccounts(viewer, candidateId, PageRequest.of(page, size))
        viewLogCommandService.recordPage(viewer.memberId, candidateId, EvidenceViewType.ACCOUNTS, page)
        return response
    }

    private fun Authentication.toViewer() =
        EvidenceViewer(memberId = name.toLong(), isAdmin = authorities.any { it.authority == "ROLE_ADMIN" })
}
