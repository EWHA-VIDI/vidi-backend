package com.vidi.domain.member.entity

import com.vidi.global.entity.BaseTimeEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.FetchType
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.time.Instant

/**
 * 조사관 가입 신청. 소속 확인 PDF와 승인·반려 결과를 기록한다.
 */
@Entity
@Table(name = "member_application")
class MemberApplication(
    investigator: Member,
    admin: Member? = null,
    pdfUrl: String,
    status: MemberApplicationStatus = MemberApplicationStatus.PENDING,
    rejectReason: String? = null,
    processedAt: Instant? = null,
) : BaseTimeEntity() {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "application_id")
    var id: Long = 0L
        protected set

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "investigator_id", nullable = false)
    var investigator: Member = investigator
        protected set

    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "admin_id")
    var admin: Member? = admin
        protected set

    @Column(name = "pdf_url", nullable = false, length = 512)
    var pdfUrl: String = pdfUrl
        protected set

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "status", nullable = false, length = 20)
    var status: MemberApplicationStatus = status
        protected set

    @Column(name = "reject_reason", columnDefinition = "TEXT")
    var rejectReason: String? = rejectReason
        protected set

    @JdbcTypeCode(SqlTypes.TIMESTAMP)
    @Column(name = "processed_at")
    var processedAt: Instant? = processedAt
        protected set
}
