package com.vidi.domain.product.service

import com.vidi.domain.product.repository.ProductRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
@Transactional(readOnly = true)
class ProductQueryService(
    private val productRepository: ProductRepository,
) {
    /** 제품 ID별 이름. */
    fun getNames(productIds: Collection<Long>): Map<Long, String> =
        productRepository.findAllById(productIds.toSet()).associate { it.id to it.name }
}
