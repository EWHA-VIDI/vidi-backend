package com.vidi.domain.member.service

import com.vidi.domain.member.dto.ApplicationState
import com.vidi.domain.member.dto.ReviewDecision
import com.vidi.domain.member.dto.ReviewRequest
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
class ApplicationReviewServiceTest
    @Autowired
    constructor(
        private val jdbc: JdbcClient,
        private val reviews: ApplicationReviewService,
        private val queries: ApplicationQueryService,
    ) {
        @Test
        fun `승인은 계정을 활성화하고 처리한 신청은 다시 심사할 수 없다`() {
            val applicant = member("applicant@example.org", "INVESTIGATOR", "PENDING")
            val admin = member("admin@example.org", "ADMIN", "ACTIVE")
            val id = application(applicant)
            reviews.review(id, admin, ReviewRequest(ReviewDecision.APPROVED)).status shouldBe ApplicationState.APPROVED
            status(applicant) shouldBe "ACTIVE"
            shouldThrow<BusinessException> { reviews.review(id, admin, ReviewRequest(ReviewDecision.APPROVED)) }
                .errorCode shouldBe ErrorCode.CONFLICT
        }

        @Test
        fun `사유를 입력해야 반려하고 상세에 사유를 보관한다`() {
            val applicant = member("applicant@example.org", "INVESTIGATOR", "PENDING")
            val admin = member("admin@example.org", "ADMIN", "ACTIVE")
            val id = application(applicant)
            shouldThrow<BusinessException> { reviews.review(id, admin, ReviewRequest(ReviewDecision.REJECTED, " ")) }
                .errorCode shouldBe ErrorCode.INVALID_INPUT
            reviews.review(id, admin, ReviewRequest(ReviewDecision.REJECTED, " 소속 확인 필요 "))
            queries.detail(id).rejectReason shouldBe "소속 확인 필요"
            queries.list(ApplicationState.REJECTED, 0, 10).content.map { it.applicationId } shouldBe listOf(id)
            status(applicant) shouldBe "REJECTED"
        }

        private fun status(id: Long) =
            jdbc
                .sql("SELECT status FROM member WHERE member_id=?")
                .param(id)
                .query(String::class.java)
                .single()

        private fun application(id: Long): Long {
            jdbc.sql("INSERT INTO member_application(investigator_id,pdf_url) VALUES(?,'test.pdf')").param(id).update()
            return jdbc.sql("SELECT LAST_INSERT_ID()").query(Long::class.java).single()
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
