package com.vidi.domain.investigation.controller

import com.vidi.domain.investigation.dto.InvestigationCandidateDetailResponse
import com.vidi.domain.investigation.dto.InvestigationCandidateSummaryResponse
import com.vidi.domain.investigation.dto.InvestigationSaveRequest
import com.vidi.domain.investigation.dto.InvestigationSaveResponse
import com.vidi.domain.investigation.entity.InvestigationStatus
import com.vidi.domain.investigation.service.InvestigationCandidateQueryService
import com.vidi.domain.investigation.service.InvestigationCommandService
import com.vidi.global.response.PageResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import org.springframework.data.domain.PageRequest
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

private const val MAX_PAGE_SIZE = 100L

@Tag(name = "조사 후보")
@RestController
@RequestMapping("/api/investigator/candidates")
@PreAuthorize("hasRole('INVESTIGATOR')")
class InvestigationCandidateController(
    private val candidateQueryService: InvestigationCandidateQueryService,
    private val investigationCommandService: InvestigationCommandService,
) {
    @GetMapping
    @Operation(
        summary = "조사 후보 목록 조회",
        description = "관리자가 전달한 후보를 전달일 최신순으로 조회한다. status를 생략하면 전체를 조회한다.",
    )
    fun getCandidates(
        @AuthenticationPrincipal memberId: String,
        @RequestParam(required = false) status: InvestigationStatus?,
        @RequestParam(defaultValue = "0")
        @Min(0, message = "페이지 번호는 0 이상이어야 합니다.")
        page: Int,
        @RequestParam(defaultValue = "20")
        @Min(1, message = "페이지 크기는 1 이상이어야 합니다.")
        @Max(MAX_PAGE_SIZE, message = "페이지 크기는 100 이하여야 합니다.")
        size: Int,
    ): PageResponse<InvestigationCandidateSummaryResponse> =
        candidateQueryService.getCandidates(memberId.toLong(), status, PageRequest.of(page, size))

    @GetMapping("/{candidateId}")
    @Operation(
        summary = "조사 후보 상세 조회",
        description = "없는 후보와 전달되지 않은 후보는 모두 NOT_FOUND로 응답한다.",
    )
    fun getCandidate(
        @AuthenticationPrincipal memberId: String,
        @PathVariable candidateId: Long,
    ): InvestigationCandidateDetailResponse = candidateQueryService.getCandidate(memberId.toLong(), candidateId)

    @PutMapping("/{candidateId}/investigation")
    @Operation(
        summary = "조사 결과 저장·수정",
        description =
            "본인 조사 결과를 저장하고, 이미 있으면 덮어쓴다. " +
                "없는 후보와 전달되지 않은 후보는 모두 NOT_FOUND로 응답한다.",
    )
    fun saveInvestigation(
        @AuthenticationPrincipal memberId: String,
        @PathVariable candidateId: Long,
        @RequestBody @Valid request: InvestigationSaveRequest,
    ): InvestigationSaveResponse =
        investigationCommandService.save(
            investigatorId = memberId.toLong(),
            candidateId = candidateId,
            result = checkNotNull(request.result),
            reason = checkNotNull(request.reason),
        )
}
