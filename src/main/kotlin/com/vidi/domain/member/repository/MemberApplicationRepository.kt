package com.vidi.domain.member.repository

import com.vidi.domain.member.entity.MemberApplication
import org.springframework.data.jpa.repository.JpaRepository

interface MemberApplicationRepository : JpaRepository<MemberApplication, Long>
