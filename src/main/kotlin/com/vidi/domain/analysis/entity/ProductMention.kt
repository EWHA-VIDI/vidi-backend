package com.vidi.domain.analysis.entity

import com.vidi.global.entity.BaseCreatedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes

/**
 * 댓글에서 찾은 제품 언급.
 */
@Entity
@Table(name = "product_mention")
class ProductMention(
    commentId: String,
    productId: Long,
    extractionMethod: ExtractionMethod,
    isPrimary: Boolean = true,
) : BaseCreatedEntity() {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "mention_id")
    var id: Long = 0L
        protected set

    @Column(name = "comment_id", nullable = false, length = 67)
    var commentId: String = commentId
        protected set

    @Column(name = "product_id", nullable = false)
    var productId: Long = productId
        protected set

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "extraction_method", nullable = false, length = 20)
    var extractionMethod: ExtractionMethod = extractionMethod
        protected set

    @Column(name = "is_primary", nullable = false)
    var isPrimary: Boolean = isPrimary
        protected set
}
