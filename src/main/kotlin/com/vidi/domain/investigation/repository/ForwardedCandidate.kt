package com.vidi.domain.investigation.repository

import java.time.Instant

/** 전달된 후보 목록 한 줄. investigated는 조회한 조사관 본인의 결과 저장 여부다. */
data class ForwardedCandidate(
    val clusterId: Long,
    val forwardedAt: Instant?,
    val investigated: Boolean,
)
