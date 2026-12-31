package com.vidi.domain.analysis.repository

import com.vidi.domain.analysis.entity.ClusterMember
import org.springframework.data.jpa.repository.JpaRepository

interface ClusterMemberRepository : JpaRepository<ClusterMember, Long> {
    fun findAllByClusterId(clusterId: Long): List<ClusterMember>
}
