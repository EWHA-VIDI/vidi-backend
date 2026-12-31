package com.vidi.domain.member.service

import com.vidi.domain.member.dto.AccessStatus
import com.vidi.domain.member.entity.MemberRole
import com.vidi.domain.member.entity.MemberStatus
import com.vidi.global.error.BusinessException
import com.vidi.global.error.ErrorCode
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.transaction.annotation.Transactional

@SpringBootTest
@Transactional
class UserAccessServiceTest
    @Autowired
    constructor(
        private val jdbc: JdbcClient,
        private val users: UserAccessService,
        private val members: MemberQueryService,
    ) {
        @Test
        fun `정지와 활성화 후 이전 세션 표식은 되살아나지 않는다`() {
            val id = member("investigator@example.org", "INVESTIGATOR", "ACTIVE")
            val original = requireNotNull(members.access(id))
            users.change(id, AccessStatus.SUSPENDED).status shouldBe MemberStatus.SUSPENDED
            val suspended = requireNotNull(members.access(id))
            (original.credentialStamp == suspended.credentialStamp) shouldBe false
            users.change(id, AccessStatus.SUSPENDED)
            members.access(id) shouldBe suspended
            val page = users.users(MemberRole.INVESTIGATOR, AccessStatus.SUSPENDED, 0, 10)
            page.content.map { it.memberId } shouldBe listOf(id)
            users.change(id, AccessStatus.ACTIVE).status shouldBe MemberStatus.ACTIVE
            (members.access(id)?.credentialStamp == original.credentialStamp) shouldBe false
        }

        @Test
        fun `관리자는 정지할 수 없다`() {
            val admin = member("admin@example.org", "ADMIN", "ACTIVE")
            val error = shouldThrow<BusinessException> { users.change(admin, AccessStatus.SUSPENDED) }
            error.errorCode shouldBe ErrorCode.FORBIDDEN
        }

        private fun member(
            email: String,
            role: String,
            status: String,
        ): Long {
            jdbc
                .sql("INSERT INTO member(login_id,email,name,password,role,status) VALUES(?,?,'테스트','test-hash',?,?)")
                .param(email)
                .param(email)
                .param(role)
                .param(status)
                .update()
            return jdbc.sql("SELECT LAST_INSERT_ID()").query(Long::class.java).single()
        }
    }
