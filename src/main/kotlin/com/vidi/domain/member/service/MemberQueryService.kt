package com.vidi.domain.member.service

import com.vidi.domain.member.repository.MemberRepository
import com.vidi.global.error.BusinessException
import com.vidi.global.error.ErrorCode
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
@Transactional(readOnly = true)
class MemberQueryService(
    private val memberRepository: MemberRepository,
) {
    fun getName(memberId: Long): String =
        memberRepository.findByIdOrNull(memberId)?.name
            ?: throw BusinessException(ErrorCode.NOT_FOUND, message = "member $memberId not found")
}
