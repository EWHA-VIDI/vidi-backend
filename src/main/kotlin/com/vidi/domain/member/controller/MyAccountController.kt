package com.vidi.domain.member.controller

import com.vidi.domain.member.controller.docs.MyAccountControllerDocs
import com.vidi.domain.member.dto.ChangePasswordRequest
import com.vidi.domain.member.dto.UpdateAccountRequest
import com.vidi.domain.member.service.MyAccountCommandService
import com.vidi.domain.member.service.MyAccountQueryService
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.security.Principal

@RestController
@RequestMapping("/api/me")
class MyAccountController(
    private val queries: MyAccountQueryService,
    private val commands: MyAccountCommandService,
) : MyAccountControllerDocs {
    @GetMapping("/status")
    override fun status(principal: Principal) = queries.status(principal.name.toLong())

    @GetMapping
    override fun profile(principal: Principal) = queries.profile(principal.name.toLong())

    @PatchMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    override fun rename(
        principal: Principal,
        @Valid @RequestBody input: UpdateAccountRequest,
    ) = commands.rename(principal.name.toLong(), input.name)

    @PatchMapping("/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    override fun password(
        principal: Principal,
        @Valid @RequestBody input: ChangePasswordRequest,
    ) = commands.changePassword(principal.name.toLong(), input)
}
