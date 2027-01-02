package com.vidi.domain.member.service

import com.vidi.domain.member.dto.AccountStatusResponse
import com.vidi.domain.member.dto.MyAccountResponse
import com.vidi.domain.member.entity.MemberApplicationStatus
import com.vidi.domain.member.entity.MemberStatus
import com.vidi.domain.member.repository.MemberApplicationRepository
import com.vidi.domain.member.repository.MemberRepository
import com.vidi.global.error.BusinessException
import com.vidi.global.error.ErrorCode
import org.springframework.beans.factory.annotation.Value
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
@Transactional(readOnly = true)
class MyAccountQueryService(
    private val members: MemberRepository,
    private val applications: MemberApplicationRepository,
    @Value("\${vidi.account.contact:}") private val contact: String,
) {
    fun profile(id: Long): MyAccountResponse {
        val member = members.findByIdOrNull(id) ?: throw BusinessException(ErrorCode.NOT_FOUND)
        val approved =
            applications.findFirstByInvestigatorIdAndStatusOrderByProcessedAtDesc(
                id,
                MemberApplicationStatus.APPROVED,
            )
        return MyAccountResponse(
            member.id,
            member.name,
            member.email,
            member.loginId,
            member.organization,
            approved?.processedAt,
        )
    }

    fun status(id: Long): AccountStatusResponse {
        val member = members.findByIdOrNull(id) ?: throw BusinessException(ErrorCode.NOT_FOUND)
        val latest = applications.findFirstByInvestigatorIdOrderByIdDesc(id)
        val rejected = member.status == MemberStatus.REJECTED && latest?.status == MemberApplicationStatus.REJECTED
        return AccountStatusResponse(
            member.status,
            member.organization,
            latest?.createdAt,
            latest?.processedAt.takeIf { rejected },
            latest?.rejectReason.takeIf { rejected },
            latest?.processedAt.takeIf { latest?.status == MemberApplicationStatus.APPROVED },
            contact.takeIf { member.status == MemberStatus.SUSPENDED && it.isNotBlank() },
        )
    }
}
