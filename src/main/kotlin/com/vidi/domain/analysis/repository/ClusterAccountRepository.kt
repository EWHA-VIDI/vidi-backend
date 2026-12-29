package com.vidi.domain.analysis.repository

import com.vidi.domain.analysis.entity.ClusterAccount
import org.springframework.data.jpa.repository.JpaRepository

interface ClusterAccountRepository : JpaRepository<ClusterAccount, Long>
