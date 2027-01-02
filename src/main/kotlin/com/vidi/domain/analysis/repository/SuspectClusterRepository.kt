package com.vidi.domain.analysis.repository

import com.vidi.domain.analysis.entity.SuspectCluster
import org.springframework.data.jpa.repository.JpaRepository

interface SuspectClusterRepository : JpaRepository<SuspectCluster, Long> {
    fun findAllByProductId(productId: Long): List<SuspectCluster>
}
