package com.vidi.domain.analysis.dto

import io.swagger.v3.oas.annotations.media.Schema
import java.math.BigDecimal

data class TimelineEvidenceResponse(
    @field:Schema(description = "후보 ID이자 군집 번호", example = "12")
    val candidateId: Long,
    val productName: String,
    @field:Schema(description = "열람자 이름. 워터마크에 쓴다", example = "김조사")
    val viewerName: String,
    @field:Schema(description = "막대 하나의 시간 폭(시간)", example = "1")
    val bucketHours: Long,
    @field:Schema(description = "업로드 후 시간대별 댓글 수. 이른 시간부터 순서대로이고 댓글이 없는 구간은 넣지 않는다")
    val buckets: List<TimeBucketResponse>,
    @field:Schema(description = "집중 구간 길이(시간)", example = "6")
    val earlyWindowHours: Long,
    @field:Schema(description = "집중 구간에 달린 군집 댓글 비율(0~1). 댓글이 없으면 null", example = "0.62")
    val earlyShare: BigDecimal?,
    @field:Schema(description = "의심 군집에 들지 않은 같은 제품 댓글의 집중 구간 비율(0~1). 그런 댓글이 없으면 null", example = "0.18")
    val baselineEarlyShare: BigDecimal?,
)

data class TimeBucketResponse(
    @field:Schema(description = "구간 시작(업로드 후 시간)", example = "0")
    val fromHour: Long,
    @field:Schema(description = "구간 댓글 수", example = "15")
    val commentCount: Int,
)
