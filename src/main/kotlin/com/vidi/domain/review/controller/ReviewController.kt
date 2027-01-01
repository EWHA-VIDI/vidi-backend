package com.vidi.domain.review.controller

import com.vidi.domain.review.controller.docs.ReviewControllerDocs
import com.vidi.domain.review.dto.ReviewDecision
import com.vidi.domain.review.dto.ReviewHistoryResponse
import com.vidi.domain.review.dto.ReviewProcessRequest
import com.vidi.domain.review.dto.ReviewProcessResponse
import com.vidi.domain.review.service.ReviewCommandService
import com.vidi.domain.review.service.ReviewHistoryQueryService
import com.vidi.global.response.PageResponse
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.data.domain.PageRequest
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.format.annotation.DateTimeFormat.ISO
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.time.LocalDate

@Tag(name = "1차 검토")
@RestController
@RequestMapping("/api")
@PreAuthorize("hasRole('ADMIN')")
class ReviewController(
    private val reviewCommandService: ReviewCommandService,
    private val reviewHistoryQueryService: ReviewHistoryQueryService,
) : ReviewControllerDocs {
    @PostMapping("/candidates/{candidateId}/review")
    override fun processReview(
        @AuthenticationPrincipal memberId: String,
        @PathVariable candidateId: Long,
        @RequestBody request: ReviewProcessRequest,
    ): ReviewProcessResponse =
        reviewCommandService.process(
            candidateId = candidateId,
            processorId = memberId.toLong(),
            decision = checkNotNull(request.decision),
            comment = checkNotNull(request.comment),
        )

    @GetMapping("/admin/reviews")
    override fun getReviews(
        @RequestParam(required = false) decision: ReviewDecision?,
        @RequestParam(required = false)
        @DateTimeFormat(iso = ISO.DATE)
        from: LocalDate?,
        @RequestParam(required = false)
        @DateTimeFormat(iso = ISO.DATE)
        to: LocalDate?,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int,
    ): PageResponse<ReviewHistoryResponse> {
        val pageable = PageRequest.of(page, size)
        return reviewHistoryQueryService.getHistory(decision, from, to, pageable)
    }
}
