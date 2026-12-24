package com.vidi.domain.auth.controller

import com.vidi.domain.auth.dto.AuthSessionResponse
import com.vidi.domain.auth.dto.LoginRequest
import com.vidi.domain.auth.service.AuthCommandService
import com.vidi.global.security.LoginSessions
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

@Tag(name = "인증")
@RestController
@RequestMapping("/api/auth")
class AuthController(
    private val auth: AuthCommandService,
    private val sessions: LoginSessions,
) {
    @Operation(summary = "이메일 로그인", description = "로그인 횟수 초과 시 LOGIN_RATE_LIMITED (429)")
    @PostMapping("/login")
    fun login(
        @Valid @RequestBody input: LoginRequest,
        request: HttpServletRequest,
        response: HttpServletResponse,
    ): AuthSessionResponse = sessions.start(request, response, auth.login(input))

    @Operation(summary = "인증 세션 갱신")
    @PostMapping("/refresh")
    fun refresh(request: HttpServletRequest): AuthSessionResponse = sessions.refresh(request)

    @Operation(summary = "로그아웃")
    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun logout(
        request: HttpServletRequest,
        response: HttpServletResponse,
    ) = sessions.logout(request, response)
}
