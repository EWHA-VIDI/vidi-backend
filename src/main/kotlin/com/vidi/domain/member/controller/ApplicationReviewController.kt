package com.vidi.domain.member.controller

import com.vidi.domain.member.controller.docs.ApplicationReviewControllerDocs
import com.vidi.domain.member.dto.ApplicationState
import com.vidi.domain.member.dto.ReviewRequest
import com.vidi.domain.member.service.ApplicationQueryService
import com.vidi.domain.member.service.ApplicationReviewService
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.security.Principal

@Tag(name = "가입 심사")
@RestController
@RequestMapping("/api/admin/applications")
class ApplicationReviewController(
    private val queries: ApplicationQueryService,
    private val commands: ApplicationReviewService,
) : ApplicationReviewControllerDocs {
    @GetMapping
    override fun list(
        @RequestParam status: ApplicationState?,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "10") size: Int,
    ) = queries.list(status, page, size)

    @GetMapping("/{id}")
    override fun detail(
        @PathVariable id: Long,
    ) = queries.detail(id)

    @PostMapping("/{id}/review")
    override fun review(
        @PathVariable id: Long,
        principal: Principal,
        @RequestBody input: ReviewRequest,
    ) = commands.review(id, principal.name.toLong(), input)
}
