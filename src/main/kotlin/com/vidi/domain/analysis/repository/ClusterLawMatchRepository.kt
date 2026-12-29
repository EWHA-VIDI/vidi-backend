package com.vidi.domain.analysis.repository

import com.vidi.domain.analysis.entity.ClusterLawMatch
import org.springframework.data.jpa.repository.JpaRepository

interface ClusterLawMatchRepository : JpaRepository<ClusterLawMatch, Long>
