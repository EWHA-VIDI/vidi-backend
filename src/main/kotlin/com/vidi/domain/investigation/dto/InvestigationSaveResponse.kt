package com.vidi.domain.investigation.dto

import com.vidi.domain.investigation.entity.InvestigationResult
import io.swagger.v3.oas.annotations.media.Schema
import java.time.Instant

data class InvestigationSaveResponse(
    @field:Schema(description = "후보 ID이자 군집 번호", example = "12")
    val candidateId: Long,
    val result: InvestigationResult,
    @field:Schema(description = "판단 근거")
    val reason: String,
    @field:Schema(description = "저장 일시")
    val savedAt: Instant,
)
