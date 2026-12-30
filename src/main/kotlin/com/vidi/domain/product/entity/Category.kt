package com.vidi.domain.product.entity

import com.vidi.global.entity.BaseTimeEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table

/**
 * 제품 카테고리.
 */
@Entity
@Table(name = "category")
class Category(
    name: String,
) : BaseTimeEntity() {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "category_id")
    var id: Long = 0L
        protected set

    @Column(name = "name", nullable = false, length = 50)
    var name: String = name
        protected set
}
