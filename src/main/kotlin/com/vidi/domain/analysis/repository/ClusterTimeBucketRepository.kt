package com.vidi.domain.analysis.repository

import com.vidi.domain.analysis.entity.ClusterTimeBucket
import org.springframework.data.jpa.repository.JpaRepository

interface ClusterTimeBucketRepository : JpaRepository<ClusterTimeBucket, Long>
