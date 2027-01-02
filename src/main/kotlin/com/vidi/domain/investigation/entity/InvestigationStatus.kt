package com.vidi.domain.investigation.entity

/**
 * 조사관 본인 기준 조사 상태. 조사 결과를 저장했으면 DONE이다.
 */
enum class InvestigationStatus {
    IN_PROGRESS,
    DONE,
}
