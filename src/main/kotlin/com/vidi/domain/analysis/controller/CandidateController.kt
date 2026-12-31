package com.vidi.domain.analysis.controller

import com.vidi.domain.analysis.controller.docs.CandidateControllerDocs
import com.vidi.domain.analysis.dto.CandidateDetailResponse
import com.vidi.domain.analysis.dto.CandidateSummaryResponse
import com.vidi.domain.analysis.service.CandidateQueryService
import com.vidi.domain.review.dto.ReviewStatus
import com.vidi.global.response.PageResponse
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.data.domain.PageRequest
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@Tag(name = "탐지 후보")
@RestController
@RequestMapping("/api/admin/candidates")
@PreAuthorize("hasRole('ADMIN')")
class CandidateController(
    private val candidateQueryService: CandidateQueryService,
) : CandidateControllerDocs {
    @GetMapping
    override fun getCandidates(
        @RequestParam(required = false) status: ReviewStatus?,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int,
    ): PageResponse<CandidateSummaryResponse> = candidateQueryService.getCandidates(status, PageRequest.of(page, size))

    @GetMapping("/{candidateId}")
    override fun getCandidate(
        @PathVariable candidateId: Long,
    ): CandidateDetailResponse = candidateQueryService.getCandidate(candidateId)
}
