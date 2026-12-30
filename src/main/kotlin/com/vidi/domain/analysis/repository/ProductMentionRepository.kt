package com.vidi.domain.analysis.repository

import com.vidi.domain.analysis.entity.ProductMention
import org.springframework.data.jpa.repository.JpaRepository

interface ProductMentionRepository : JpaRepository<ProductMention, Long>
