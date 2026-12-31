package com.vidi.domain.member.service

import com.vidi.domain.member.entity.MemberRole
import com.vidi.domain.member.entity.MemberStatus
import com.vidi.domain.member.repository.MemberRepository
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

data class MemberAccess(
    val id: Long,
    val role: MemberRole,
    val status: MemberStatus,
)

@Service
@Transactional(readOnly = true)
class MemberQueryService(
    private val members: MemberRepository,
) {
    fun credentials(email: String): Pair<Long, String>? = members.findByEmail(email)?.let { it.id to it.password }

    fun access(id: Long): MemberAccess? = members.findByIdOrNull(id)?.let { MemberAccess(it.id, it.role, it.status) }
}
