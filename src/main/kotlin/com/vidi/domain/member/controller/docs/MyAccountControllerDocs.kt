package com.vidi.domain.member.controller.docs

import com.vidi.domain.member.dto.AccountStatusResponse
import com.vidi.domain.member.dto.ChangePasswordRequest
import com.vidi.domain.member.dto.MyAccountResponse
import com.vidi.domain.member.dto.UpdateAccountRequest
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import java.security.Principal

@Tag(name = "내 계정")
interface MyAccountControllerDocs {
    @Operation(summary = "가입 상태 조회", description = "로그인한 본인의 최신 신청 상태와 반려 사유를 조회합니다.")
    fun status(principal: Principal): AccountStatusResponse

    @Operation(summary = "내 계정 조회")
    fun profile(principal: Principal): MyAccountResponse

    @Operation(summary = "내 이름 수정", description = "소속 변경은 관리자가 확인해야 합니다.")
    fun rename(
        principal: Principal,
        input: UpdateAccountRequest,
    )

    @Operation(summary = "비밀번호 변경", description = "변경 후 모든 기기에서 다시 로그인해야 합니다.")
    fun password(
        principal: Principal,
        input: ChangePasswordRequest,
    )
}
