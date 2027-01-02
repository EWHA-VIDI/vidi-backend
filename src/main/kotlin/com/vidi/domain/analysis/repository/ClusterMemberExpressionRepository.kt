package com.vidi.domain.analysis.repository

import com.vidi.domain.analysis.entity.ClusterMemberExpression
import org.springframework.data.jpa.repository.JpaRepository

interface ClusterMemberExpressionRepository : JpaRepository<ClusterMemberExpression, Long>
