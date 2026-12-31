package com.vidi.domain.member.controller.docs

import com.vidi.domain.member.dto.AccessStatus
import com.vidi.domain.member.dto.ChangeAccessRequest
import com.vidi.domain.member.dto.UserSummary
import com.vidi.domain.member.entity.MemberRole
import com.vidi.global.response.PageResponse
import io.swagger.v3.oas.annotations.Operation

interface UserAccessControllerDocs {
    @Operation(summary = "사용자 목록 조회", description = "최근 접속 순으로 활성·정지 계정을 조회합니다.")
    fun users(
        role: MemberRole?,
        status: AccessStatus?,
        page: Int,
        size: Int,
    ): PageResponse<UserSummary>

    @Operation(summary = "조사관 정지·재활성화", description = "상태를 변경하면 이전에 발급된 세션을 폐기합니다.")
    fun change(
        memberId: Long,
        input: ChangeAccessRequest,
    ): UserSummary
}
