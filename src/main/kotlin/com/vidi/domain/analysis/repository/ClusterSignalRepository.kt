package com.vidi.domain.analysis.repository

import com.vidi.domain.analysis.entity.ClusterSignal
import org.springframework.data.jpa.repository.JpaRepository

interface ClusterSignalRepository : JpaRepository<ClusterSignal, Long> {
    fun findAllByClusterId(clusterId: Long): List<ClusterSignal>
}
