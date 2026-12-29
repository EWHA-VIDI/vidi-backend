package com.vidi.domain.analysis.dto

import com.vidi.domain.analysis.entity.EvidenceViewType
import io.swagger.v3.oas.annotations.media.Schema
import java.time.Instant

data class EvidenceViewLogResponse(
    val viewLogId: Long,
    val viewerId: Long,
    @field:Schema(description = "열람자 이름", example = "김조사")
    val viewerName: String,
    @field:Schema(description = "열람 시각(UTC)", example = "2026-12-29T01:00:00Z")
    val viewedAt: Instant,
    @field:Schema(description = "후보 ID이자 군집 번호", example = "12")
    val candidateId: Long,
    @field:Schema(description = "대표 제품명", example = "루미에 앰플 세럼")
    val productName: String,
    @field:Schema(description = "열람한 탭")
    val view: EvidenceViewType,
)
