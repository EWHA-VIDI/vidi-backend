package com.vidi.domain.member.controller.docs

import com.vidi.domain.member.dto.ApplicationReview
import com.vidi.domain.member.dto.ApplicationState
import com.vidi.domain.member.dto.ReviewRequest
import com.vidi.global.response.PageResponse
import io.swagger.v3.oas.annotations.Operation
import java.security.Principal

interface ApplicationReviewControllerDocs {
    @Operation(summary = "가입 신청 목록 조회")
    fun list(
        status: ApplicationState?,
        page: Int,
        size: Int,
    ): PageResponse<ApplicationReview>

    @Operation(summary = "가입 신청 상세 조회", description = "관리자 전용 서류 API 경로를 포함합니다.")
    fun detail(id: Long): ApplicationReview

    @Operation(summary = "가입 신청 승인·반려", description = "대기 중인 신청만 처리합니다. 반려 사유는 필수입니다.")
    fun review(
        id: Long,
        principal: Principal,
        input: ReviewRequest,
    ): ApplicationReview
}
