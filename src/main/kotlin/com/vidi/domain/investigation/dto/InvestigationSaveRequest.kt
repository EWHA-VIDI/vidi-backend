package com.vidi.domain.investigation.dto

import com.vidi.domain.investigation.entity.InvestigationResult
import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Size

private const val MAX_REASON_LENGTH = 1000

data class InvestigationSaveRequest(
    @field:NotNull(message = "판단 결과를 선택해 주세요.")
    @field:Schema(description = "판단 결과. SUSPECTED(광고 의심), NOT_AD(광고 아님), HOLD(보류)", example = "SUSPECTED")
    val result: InvestigationResult?,
    @field:NotBlank(message = "판단 근거를 입력해 주세요.")
    @field:Size(max = MAX_REASON_LENGTH, message = "판단 근거는 1000자 이하여야 합니다.")
    @field:Schema(description = "판단 근거", example = "같은 문장 틀이 계정 6개에서 2시간 안에 반복됨")
    val reason: String?,
)
