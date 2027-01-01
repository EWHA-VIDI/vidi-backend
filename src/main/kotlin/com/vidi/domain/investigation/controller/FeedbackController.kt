package com.vidi.domain.investigation.controller

import com.vidi.domain.investigation.controller.docs.FeedbackControllerDocs
import com.vidi.domain.investigation.dto.FeedbackResponse
import com.vidi.domain.investigation.service.FeedbackQueryService
import com.vidi.global.response.PageResponse
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.data.domain.PageRequest
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@Tag(name = "피드백")
@RestController
@RequestMapping("/api/admin/feedbacks")
@PreAuthorize("hasRole('ADMIN')")
class FeedbackController(
    private val feedbackQueryService: FeedbackQueryService,
) : FeedbackControllerDocs {
    @GetMapping
    override fun getFeedbacks(
        @RequestParam(required = false) candidateId: Long?,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int,
    ): PageResponse<FeedbackResponse> = feedbackQueryService.getFeedbacks(candidateId, PageRequest.of(page, size))
}
