package com.vidi.domain.investigation.dto

import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

private const val MAX_CONTENT_LENGTH = 1000

data class FeedbackCreateRequest(
    @field:NotBlank(message = "의견을 입력해 주세요.")
    @field:Size(max = MAX_CONTENT_LENGTH, message = "의견은 1000자 이하여야 합니다.")
    @field:Schema(description = "관리자에게 보낼 의견", example = "같은 계정으로 묶인 근거를 찾기 어렵습니다.")
    val content: String?,
)
