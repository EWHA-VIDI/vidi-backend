package com.vidi.domain.product.repository

import com.vidi.domain.product.entity.Product
import org.springframework.data.jpa.repository.JpaRepository

interface ProductRepository : JpaRepository<Product, Long> {
    fun findAllByDictionaryIdIn(dictionaryIds: Collection<String>): List<Product>
}
