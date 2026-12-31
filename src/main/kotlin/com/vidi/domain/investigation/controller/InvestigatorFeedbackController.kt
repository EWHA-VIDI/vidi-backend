package com.vidi.domain.investigation.controller

import com.vidi.domain.investigation.controller.docs.InvestigatorFeedbackControllerDocs
import com.vidi.domain.investigation.dto.FeedbackCreateRequest
import com.vidi.domain.investigation.dto.FeedbackCreateResponse
import com.vidi.domain.investigation.service.FeedbackCommandService
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

@Tag(name = "피드백")
@RestController
@RequestMapping("/api/investigator/candidates/{candidateId}/feedbacks")
@PreAuthorize("hasRole('INVESTIGATOR')")
class InvestigatorFeedbackController(
    private val feedbackCommandService: FeedbackCommandService,
) : InvestigatorFeedbackControllerDocs {
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    override fun createFeedback(
        @AuthenticationPrincipal memberId: String,
        @PathVariable candidateId: Long,
        @RequestBody @Valid request: FeedbackCreateRequest,
    ): FeedbackCreateResponse =
        feedbackCommandService.create(
            investigatorId = memberId.toLong(),
            candidateId = candidateId,
            content = checkNotNull(request.content),
        )
}
