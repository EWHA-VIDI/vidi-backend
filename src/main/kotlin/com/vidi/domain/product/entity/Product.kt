package com.vidi.domain.product.entity

import com.vidi.global.entity.BaseTimeEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.FetchType
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table

/**
 * 제품 사전의 제품. dictionaryId는 제품 사전 파일의 ID(P0001)다.
 */
@Entity
@Table(name = "product")
class Product(
    category: Category,
    name: String,
    dictionaryId: String? = null,
) : BaseTimeEntity() {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "product_id")
    var id: Long = 0L
        protected set

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    var category: Category = category
        protected set

    @Column(name = "name", nullable = false, length = 50)
    var name: String = name
        protected set

    @Column(name = "dictionary_id", length = 20, unique = true)
    var dictionaryId: String? = dictionaryId
        protected set
}
