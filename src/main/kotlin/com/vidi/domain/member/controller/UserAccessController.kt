package com.vidi.domain.member.controller

import com.vidi.domain.member.controller.docs.UserAccessControllerDocs
import com.vidi.domain.member.dto.AccessStatus
import com.vidi.domain.member.dto.ChangeAccessRequest
import com.vidi.domain.member.entity.MemberRole
import com.vidi.domain.member.service.UserAccessService
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@Tag(name = "사용자 관리")
@RestController
@RequestMapping("/api/admin/users")
class UserAccessController(
    private val service: UserAccessService,
) : UserAccessControllerDocs {
    @GetMapping
    override fun users(
        @RequestParam role: MemberRole?,
        @RequestParam status: AccessStatus?,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "10") size: Int,
    ) = service.users(role, status, page, size)

    @PatchMapping("/{memberId}/status")
    override fun change(
        @PathVariable memberId: Long,
        @RequestBody input: ChangeAccessRequest,
    ) = service.change(memberId, input.status)
}
