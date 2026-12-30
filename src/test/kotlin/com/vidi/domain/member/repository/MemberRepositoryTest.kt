package com.vidi.domain.member.repository

import com.vidi.domain.member.entity.Member
import com.vidi.domain.member.entity.MemberRole
import com.vidi.domain.member.entity.MemberStatus
import com.vidi.support.MutableClock
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import jakarta.persistence.EntityManager
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Primary
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.data.repository.findByIdOrNull
import org.springframework.transaction.annotation.Transactional
import java.time.Instant

@SpringBootTest
@Transactional
class MemberRepositoryTest
    @Autowired
    constructor(
        private val memberRepository: MemberRepository,
        private val entityManager: EntityManager,
        private val clock: MutableClock,
    ) {
        @TestConfiguration(proxyBeanMethods = false)
        class ClockTestConfig {
            @Bean
            @Primary
            fun mutableClock(): MutableClock = MutableClock(CREATED)
        }

        @Test
        fun `저장하면 기본 권한과 상태로 생성 시각과 수정 시각이 기록된다`() {
            clock.now = CREATED

            val saved = memberRepository.saveAndFlush(member())
            entityManager.clear()

            val found = memberRepository.findByIdOrNull(saved.id).shouldNotBeNull()
            found.role shouldBe MemberRole.INVESTIGATOR
            found.status shouldBe MemberStatus.PENDING
            found.createdAt shouldBe CREATED
            found.updatedAt shouldBe CREATED
        }

        @Test
        fun `변경해서 저장하면 수정 시각만 바뀐다`() {
            clock.now = CREATED
            val saved = memberRepository.saveAndFlush(member())

            clock.now = UPDATED
            saved.recordLogin(UPDATED)
            memberRepository.saveAndFlush(saved)
            entityManager.clear()

            val found = memberRepository.findByIdOrNull(saved.id).shouldNotBeNull()
            found.lastLoginAt shouldBe UPDATED
            found.createdAt shouldBe CREATED
            found.updatedAt shouldBe UPDATED
        }

        @Test
        fun `이미 가입한 이메일로 저장하면 유니크 제약으로 거부된다`() {
            memberRepository.saveAndFlush(member())

            val exception =
                shouldThrow<DataIntegrityViolationException> {
                    memberRepository.saveAndFlush(member(loginId = "investigator-other"))
                }
            exception.mostSpecificCause.message shouldContain "uk_member_email"
        }

        private fun member(loginId: String = "investigator-test") =
            Member(
                loginId = loginId,
                password = "{bcrypt}hash",
                name = "조사관",
                email = "investigator@example.com",
                organization = "테스트 기관",
            )

        companion object {
            private val CREATED = Instant.parse("2026-12-20T00:00:00Z")
            private val UPDATED = Instant.parse("2026-12-20T01:30:00.123456Z")
        }
    }
