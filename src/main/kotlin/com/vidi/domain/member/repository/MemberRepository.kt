package com.vidi.domain.member.repository

import com.vidi.domain.member.entity.Member
import com.vidi.domain.member.entity.MemberRole
import com.vidi.domain.member.entity.MemberStatus
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query

interface MemberRepository : JpaRepository<Member, Long> {
    fun findByEmail(email: String): Member?

    @Query(
        """select m.id as id, m.role as role, m.status as status, m.password as password,
            m.accessRevision as accessRevision from Member m where m.id = :id""",
    )
    fun findAccessById(id: Long): AccessState?

    interface AccessState {
        val id: Long
        val role: MemberRole
        val status: MemberStatus
        val password: String
        val accessRevision: Long
    }
}
