package com.vidi.domain.member.repository

import com.vidi.domain.member.entity.MemberApplication
import com.vidi.domain.member.entity.MemberApplicationStatus
import org.springframework.data.jpa.repository.JpaRepository

interface MemberApplicationRepository : JpaRepository<MemberApplication, Long> {
    fun findFirstByInvestigatorIdOrderByIdDesc(id: Long): ApplicationStatusProjection?

    fun findFirstByInvestigatorIdAndStatusOrderByProcessedAtDesc(
        id: Long,
        status: MemberApplicationStatus,
    ): ApplicationStatusProjection?
}
