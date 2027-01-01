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
 * 수집 주제. 영상 검색에 쓸 시드 키워드를 가진다.
 */
@Entity
@Table(name = "topic")
class Topic(
    category: Category,
    name: String,
    seedKeywords: String,
) : BaseTimeEntity() {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "topic_id")
    var id: Long = 0L
        protected set

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    var category: Category = category
        protected set

    @Column(name = "name", nullable = false, length = 50)
    var name: String = name
        protected set

    @Column(name = "seed_keywords", nullable = false, columnDefinition = "TEXT")
    var seedKeywords: String = seedKeywords
        protected set
}
