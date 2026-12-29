package com.vidi.domain.analysis.dto

import com.vidi.domain.analysis.entity.EvidenceViewType
import io.swagger.v3.oas.annotations.media.Schema
import org.springframework.format.annotation.DateTimeFormat
import java.time.LocalDate

/** 열람 기록 검색 조건. 비운 조건은 적용하지 않는다. */
data class EvidenceViewLogSearchRequest(
    @field:Schema(description = "열람자 이름의 일부", example = "김조사")
    val viewerName: String?,
    @field:Schema(description = "열람일 시작(한국 시간, 이 날짜 포함)", example = "2026-12-01")
    @field:DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    val from: LocalDate?,
    @field:Schema(description = "열람일 끝(한국 시간, 이 날짜 포함)", example = "2026-12-31")
    @field:DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    val to: LocalDate?,
    @field:Schema(description = "후보 ID이자 군집 번호", example = "12")
    val candidateId: Long?,
    @field:Schema(description = "열람한 탭")
    val view: EvidenceViewType?,
)
