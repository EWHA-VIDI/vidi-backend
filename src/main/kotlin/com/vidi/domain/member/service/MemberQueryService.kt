package com.vidi.domain.member.service

import com.vidi.domain.member.entity.MemberRole
import com.vidi.domain.member.entity.MemberStatus
import com.vidi.domain.member.repository.MemberRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.security.MessageDigest
import java.util.HexFormat

data class MemberAccess(
    val id: Long,
    val role: MemberRole,
    val status: MemberStatus,
    val credentialStamp: String,
)

@Service
@Transactional(readOnly = true)
class MemberQueryService(
    private val members: MemberRepository,
) {
    fun credentials(email: String): Pair<Long, String>? = members.findByEmail(email)?.let { it.id to it.password }

    fun access(id: Long): MemberAccess? =
        members.findAccessById(id)?.let { member ->
            val credentials = "${member.password}:${member.accessRevision}"
            val digest = MessageDigest.getInstance("SHA-256").digest(credentials.toByteArray())
            MemberAccess(member.id, member.role, member.status, HexFormat.of().formatHex(digest))
        }
}
