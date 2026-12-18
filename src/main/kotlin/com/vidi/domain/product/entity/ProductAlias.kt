package com.vidi.domain.product.entity

import com.vidi.global.entity.BaseCreatedEntity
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
 * 댓글에서 제품을 찾을 때 쓰는 제품 별칭.
 */
@Entity
@Table(name = "product_alias")
class ProductAlias(
    product: Product,
    alias: String,
) : BaseCreatedEntity() {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "alias_id")
    var id: Long = 0L
        protected set

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    var product: Product = product
        protected set

    @Column(name = "alias", nullable = false, length = 50)
    var alias: String = alias
        protected set
}
