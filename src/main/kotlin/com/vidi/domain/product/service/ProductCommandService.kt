package com.vidi.domain.product.service

import com.vidi.domain.product.entity.Product
import com.vidi.domain.product.repository.CategoryRepository
import com.vidi.domain.product.repository.ProductRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class ProductCommandService(
    private val productRepository: ProductRepository,
    private val categoryRepository: CategoryRepository,
) {
    /**
     * 제품 사전 ID별 product ID를 돌려준다. 아직 없는 제품은 [categoryId] 카테고리로 만든다.
     *
     * @param names 제품 사전 ID별 제품명
     */
    @Transactional
    fun getOrCreateIds(
        categoryId: Long,
        names: Map<String, String>,
    ): Map<String, Long> {
        val existing = productRepository.findAllByDictionaryIdIn(names.keys)
        val category = categoryRepository.getReferenceById(categoryId)
        val created =
            (names.keys - existing.mapNotNull { it.dictionaryId }.toSet())
                .map { Product(category = category, name = names.getValue(it), dictionaryId = it) }
        return (existing + productRepository.saveAll(created)).associate { checkNotNull(it.dictionaryId) to it.id }
    }
}
