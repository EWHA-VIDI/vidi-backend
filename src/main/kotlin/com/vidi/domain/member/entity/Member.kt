package com.vidi.domain.member.entity

import com.vidi.global.entity.BaseTimeEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import org.hibernate.annotations.DynamicUpdate
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.time.Instant

/**
 * 회원. 관리자와 조사관을 role로 구분한다.
 *
 * 가입하면 PENDING 상태로 시작하고, 상태와 최근 접속 시각은 메서드로만 바꾼다.
 */
@Entity
@DynamicUpdate
@Table(name = "member")
class Member(
    loginId: String,
    password: String,
    name: String,
    email: String,
    organization: String?,
    role: MemberRole = MemberRole.INVESTIGATOR,
) : BaseTimeEntity() {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "member_id")
    var id: Long = 0L
        protected set

    @Column(name = "login_id", nullable = false, length = 50, unique = true)
    var loginId: String = loginId
        protected set

    @Column(name = "password", nullable = false, length = 255)
    var password: String = password
        protected set

    @Column(name = "name", nullable = false, length = 20)
    var name: String = name
        protected set

    @Column(name = "email", nullable = false, length = 100, unique = true)
    var email: String = email
        protected set

    @Column(name = "organization", length = 50)
    var organization: String? = organization
        protected set

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "role", nullable = false, length = 20)
    var role: MemberRole = role
        protected set

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "status", nullable = false, length = 20)
    var status: MemberStatus = MemberStatus.PENDING
        protected set

    @JdbcTypeCode(SqlTypes.TIMESTAMP)
    @Column(name = "last_login_at")
    var lastLoginAt: Instant? = null
        protected set

    fun changePassword(encodedPassword: String) {
        password = encodedPassword
    }

    /** 로그인에 성공한 시각을 기록한다. */
    fun recordLogin(at: Instant) {
        lastLoginAt = at
    }
}
