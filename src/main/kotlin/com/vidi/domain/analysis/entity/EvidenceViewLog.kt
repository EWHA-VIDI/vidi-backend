package com.vidi.domain.analysis.entity

import com.vidi.global.entity.BaseCreatedEntity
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

/** 증거 상세 열람 기록. 생성 시각이 열람 시각이고, 한 번 남기면 바꾸지 않는다. */
@Entity
@Table(name = "evidence_view_log")
class EvidenceViewLog(
    viewerId: Long,
    cluster: SuspectCluster,
    viewType: EvidenceViewType,
) : BaseCreatedEntity() {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "evidence_view_log_id")
    var id: Long = 0L
        protected set

    @Column(name = "viewer_id", nullable = false)
    var viewerId: Long = viewerId
        protected set

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cluster_id", nullable = false)
    var cluster: SuspectCluster = cluster
        protected set

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "view_type", nullable = false, length = 20)
    var viewType: EvidenceViewType = viewType
        protected set
}
