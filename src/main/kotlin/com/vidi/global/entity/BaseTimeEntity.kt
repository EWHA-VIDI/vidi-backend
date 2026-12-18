package com.vidi.global.entity

import jakarta.persistence.Column
import jakarta.persistence.MappedSuperclass
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import org.springframework.data.annotation.LastModifiedDate
import java.time.Instant

/**
 * 생성 시각과 수정 시각을 기록하는 엔티티의 부모 클래스.
 *
 * 수정 시각은 엔티티가 변경되어 저장될 때 JPA Auditing이 갱신한다.
 */
@MappedSuperclass
abstract class BaseTimeEntity : BaseCreatedEntity() {
    @LastModifiedDate
    @JdbcTypeCode(SqlTypes.TIMESTAMP)
    @Column(name = "updated_at", nullable = false)
    lateinit var updatedAt: Instant
        protected set
}
