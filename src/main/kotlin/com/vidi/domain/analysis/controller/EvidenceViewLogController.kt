package com.vidi.domain.analysis.controller

import com.vidi.domain.analysis.dto.EvidenceViewLogResponse
import com.vidi.domain.analysis.dto.EvidenceViewLogSearchRequest
import com.vidi.domain.analysis.service.EvidenceViewLogQueryService
import com.vidi.global.response.PageResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import org.springdoc.core.annotations.ParameterObject
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.ModelAttribute
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

private const val MAX_PAGE_SIZE = 100L

@Tag(name = "증거 열람 기록")
@RestController
@RequestMapping("/api/admin/evidence-view-logs")
@PreAuthorize("hasRole('ADMIN')")
class EvidenceViewLogController(
    private val viewLogQueryService: EvidenceViewLogQueryService,
) {
    @GetMapping
    @Operation(
        summary = "증거 열람 기록 조회",
        description = "누가 언제 어떤 증거를 열람했는지 최신순으로 조회한다. 조건을 여러 개 주면 모두 맞는 기록만 나온다.",
    )
    fun getViewLogs(
        @ParameterObject @ModelAttribute request: EvidenceViewLogSearchRequest,
        @RequestParam(defaultValue = "0")
        @Min(0, message = "페이지 번호는 0 이상이어야 합니다.")
        page: Int,
        @RequestParam(defaultValue = "20")
        @Min(1, message = "페이지 크기는 1 이상이어야 합니다.")
        @Max(MAX_PAGE_SIZE, message = "페이지 크기는 100 이하여야 합니다.")
        size: Int,
    ): PageResponse<EvidenceViewLogResponse> = viewLogQueryService.getViewLogs(request, page, size)
}
