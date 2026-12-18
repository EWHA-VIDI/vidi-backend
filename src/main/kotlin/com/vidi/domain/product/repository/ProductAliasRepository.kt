package com.vidi.domain.product.repository

import com.vidi.domain.product.entity.ProductAlias
import org.springframework.data.jpa.repository.JpaRepository

interface ProductAliasRepository : JpaRepository<ProductAlias, Long>
