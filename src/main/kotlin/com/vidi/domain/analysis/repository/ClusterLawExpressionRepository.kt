package com.vidi.domain.analysis.repository

import com.vidi.domain.analysis.entity.ClusterLawExpression
import org.springframework.data.jpa.repository.JpaRepository

interface ClusterLawExpressionRepository : JpaRepository<ClusterLawExpression, Long>
