package com.vidi.domain.analysis.repository

import com.vidi.domain.analysis.entity.ClusterVideo
import org.springframework.data.jpa.repository.JpaRepository

interface ClusterVideoRepository : JpaRepository<ClusterVideo, Long>
