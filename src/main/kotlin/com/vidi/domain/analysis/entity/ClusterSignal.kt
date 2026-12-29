package com.vidi.domain.analysis.entity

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
import java.math.BigDecimal

/**
 * 군집의 신호별 값과 점수 기여도, 기준 충족 여부, 수치 근거 문장.
 */
@Entity
@Table(name = "cluster_signal")
class ClusterSignal(
    cluster: SuspectCluster,
    signalType: SignalType,
    signalValue: BigDecimal,
    contribution: BigDecimal? = null,
    isMet: Boolean? = null,
    evidence: String? = null,
) {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "signal_id")
    var id: Long = 0L
        protected set

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cluster_id", nullable = false)
    var cluster: SuspectCluster = cluster
        protected set

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "signal_type", nullable = false, length = 30)
    var signalType: SignalType = signalType
        protected set

    @Column(name = "signal_value", nullable = false, precision = 10, scale = 4)
    var signalValue: BigDecimal = signalValue
        protected set

    @Column(name = "contribution", precision = 5, scale = 4)
    var contribution: BigDecimal? = contribution
        protected set

    @Column(name = "is_met")
    var isMet: Boolean? = isMet
        protected set

    @Column(name = "evidence", length = 500)
    var evidence: String? = evidence
        protected set
}
