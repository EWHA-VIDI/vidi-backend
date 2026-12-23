package com.vidi.domain.auth.controller

import com.vidi.domain.auth.dto.AuthSession
import com.vidi.domain.auth.dto.LoginRequest
import com.vidi.domain.auth.service.AuthService
import com.vidi.global.security.LoginSessions
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/auth")
class AuthController(
    private val auth: AuthService,
    private val sessions: LoginSessions,
) {
    @PostMapping("/login", consumes = [MediaType.APPLICATION_JSON_VALUE])
    fun login(
        @Valid @RequestBody input: LoginRequest,
        request: HttpServletRequest,
        response: HttpServletResponse,
    ): AuthSession = sessions.start(request, response, auth.login(input))

    @PostMapping("/refresh")
    fun refresh(request: HttpServletRequest): AuthSession = sessions.refresh(request)

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun logout(
        request: HttpServletRequest,
        response: HttpServletResponse,
    ) = sessions.logout(request, response)
}
