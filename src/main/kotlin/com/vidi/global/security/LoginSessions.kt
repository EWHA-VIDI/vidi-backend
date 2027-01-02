package com.vidi.global.security

import com.vidi.domain.auth.dto.AuthSessionResponse
import com.vidi.domain.member.service.MemberAccess
import com.vidi.domain.member.service.MemberQueryService
import com.vidi.global.error.BusinessException
import com.vidi.global.error.ErrorCode
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import jakarta.servlet.http.HttpSession
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.HttpHeaders
import org.springframework.http.ResponseCookie
import org.springframework.stereotype.Component
import java.util.UUID

@Component
class LoginSessions(
    private val members: MemberQueryService,
    private val jwt: JwtProvider,
    @Value("\${server.servlet.session.cookie.secure}") private val secure: Boolean,
) {
    private class Login(
        val memberId: Long,
        val credentialStamp: String,
        val subject: String,
        val csrf: String,
    )

    fun start(
        request: HttpServletRequest,
        response: HttpServletResponse,
        member: MemberAccess,
    ): AuthSessionResponse {
        invalidate(request)
        // JWT에는 세션 쿠키 값과 독립적인 식별자만 넣는다.
        val login = Login(member.id, member.credentialStamp, UUID.randomUUID().toString(), UUID.randomUUID().toString())
        request.session.setAttribute(KEY, login)
        cookie(response, "XSRF-TOKEN", login.csrf)
        return AuthSessionResponse(jwt.createAccessToken(login.subject), member.role, member.status)
    }

    fun current(
        request: HttpServletRequest,
        subject: String,
    ): MemberAccess? = login(request)?.takeIf { it.subject == subject }?.let(::currentMember)

    // 세션 없음, 인증 없음, 동시 폐기를 각각 동일한 401로 정규화한다.
    @Suppress("ThrowsCount")
    fun refresh(request: HttpServletRequest): AuthSessionResponse {
        val login = verified(request) ?: throw BusinessException(ErrorCode.UNAUTHORIZED)
        val session = request.getSession(false) ?: throw BusinessException(ErrorCode.UNAUTHORIZED)
        val requestedId = request.requestedSessionId ?: session.id
        return synchronized(login) {
            // 겹친 요청은 이미 교체된 ID로 다시 회전하지 않는다. 거절 응답은 쿠키를 변경하지 않는다.
            try {
                refreshSession(request, session, login, requestedId)
            } catch (ex: IllegalStateException) {
                throw BusinessException(ErrorCode.UNAUTHORIZED, cause = ex)
            }
        }
    }

    private fun refreshSession(
        request: HttpServletRequest,
        session: HttpSession,
        login: Login,
        requestedId: String,
    ): AuthSessionResponse {
        if (session.id != requestedId || session.getAttribute(KEY) !== login) {
            throw BusinessException(ErrorCode.UNAUTHORIZED)
        }
        val member =
            currentMember(login) ?: run {
                invalidate(request)
                throw BusinessException(ErrorCode.UNAUTHORIZED)
            }
        request.changeSessionId()
        return AuthSessionResponse(jwt.createAccessToken(login.subject), member.role, member.status)
    }

    fun logout(
        request: HttpServletRequest,
        response: HttpServletResponse,
    ) {
        val login = verified(request) ?: return
        val target = request.getHeader("X-VIDI-Login")
        if (target != null && target != login.subject) return
        invalidate(request)
        cookie(response, "VIDI_SESSION", "")
        cookie(response, "XSRF-TOKEN", "")
    }

    private fun currentMember(login: Login): MemberAccess? {
        val member = members.access(login.memberId)
        return member?.takeIf { it.credentialStamp == login.credentialStamp }
    }

    private fun invalidate(request: HttpServletRequest) {
        try {
            request.getSession(false)?.invalidate()
        } catch (_: IllegalStateException) {
            // 동시 로그아웃이 먼저 세션을 폐기한 경우.
        }
    }

    private fun login(request: HttpServletRequest): Login? =
        try {
            request.getSession(false)?.getAttribute(KEY) as? Login
        } catch (_: IllegalStateException) {
            null
        }

    private fun verified(request: HttpServletRequest): Login? {
        val login = login(request) ?: return null
        if (login.csrf != request.getHeader("X-XSRF-TOKEN")) throw BusinessException(ErrorCode.FORBIDDEN)
        return login
    }

    private fun cookie(
        response: HttpServletResponse,
        name: String,
        value: String,
    ) {
        val cookie =
            ResponseCookie
                .from(name, value)
                .path("/")
                .secure(secure)
                .sameSite("Strict")
                .httpOnly(name == "VIDI_SESSION")
        if (value.isEmpty()) cookie.maxAge(0)
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.build().toString())
    }

    private companion object {
        const val KEY = "vidi.login"
    }
}
