package com.vidi.domain.analysis.entity

import com.fasterxml.jackson.annotation.JsonProperty

/**
 * 분석한 데이터의 출처. 증거 JSON의 sourceKind와 같다.
 */
enum class SourceKind {
    @JsonProperty("synthetic")
    SYNTHETIC,

    @JsonProperty("youtube")
    YOUTUBE,
}
