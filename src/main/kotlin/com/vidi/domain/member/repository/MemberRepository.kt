package com.vidi.domain.member.repository

import com.vidi.domain.member.entity.Member
import org.springframework.data.jpa.repository.JpaRepository

interface MemberRepository : JpaRepository<Member, Long> {
    fun findAllByNameContaining(name: String): List<Member>
}
