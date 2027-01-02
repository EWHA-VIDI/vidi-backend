package com.vidi.global.security

import com.vidi.domain.member.entity.MemberRole
import com.vidi.domain.member.entity.MemberStatus
import com.vidi.domain.member.service.MemberAccess
import com.vidi.domain.member.service.MemberQueryService
import com.vidi.global.error.BusinessException
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Test
import org.springframework.mock.web.MockHttpServletRequest
import org.springframework.mock.web.MockHttpServletResponse
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class LoginSessionsTest {
    @Test
    fun `같은 세션의 동시 갱신은 한 번만 ID를 교체한다`() {
        val member = MemberAccess(42L, MemberRole.INVESTIGATOR, MemberStatus.ACTIVE, "test-stamp")
        val members = mockk<MemberQueryService> { every { access(42L) } returns member }
        val jwt = mockk<JwtProvider> { every { createAccessToken(any()) } returns "token" }
        val sessions = LoginSessions(members, jwt, false)
        val initial = MockHttpServletRequest()
        val response = MockHttpServletResponse()
        sessions.start(initial, response, member)
        val session = requireNotNull(initial.session)
        val originalId = session.id
        val csrf = requireNotNull(response.getCookie("XSRF-TOKEN")).value
        val requests =
            List(2) {
                MockHttpServletRequest().apply {
                    setSession(session)
                    requestedSessionId = originalId
                    addHeader("X-XSRF-TOKEN", csrf)
                }
            }
        val gate = CountDownLatch(1)
        Executors.newFixedThreadPool(2).use { executor ->
            val results =
                requests.map { request ->
                    executor.submit<Boolean> {
                        gate.await()
                        try {
                            sessions.refresh(request)
                            true
                        } catch (_: BusinessException) {
                            false
                        }
                    }
                }
            gate.countDown()
            results.count { it.get(5, TimeUnit.SECONDS) } shouldBe 1
        }
        session.id shouldNotBe originalId
    }
}
