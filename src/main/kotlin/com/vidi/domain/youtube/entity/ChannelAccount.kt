package com.vidi.domain.youtube.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.time.Instant

/**
 * 유튜브 채널(업로더와 댓글 작성자). ID는 가명 채널 ID다.
 */
@Entity
@Table(name = "channel_account")
class ChannelAccount(
    channelId: String,
    channelName: String? = null,
    channelPublishedAt: Instant? = null,
    subscriberCount: Long? = null,
    collectedAt: Instant,
) {
    @Id
    @Column(name = "channel_id", length = 67)
    var channelId: String = channelId
        protected set

    @Column(name = "channel_name", length = 100)
    var channelName: String? = channelName
        protected set

    @JdbcTypeCode(SqlTypes.TIMESTAMP)
    @Column(name = "channel_published_at")
    var channelPublishedAt: Instant? = channelPublishedAt
        protected set

    @Column(name = "subscriber_count")
    var subscriberCount: Long? = subscriberCount
        protected set

    @JdbcTypeCode(SqlTypes.TIMESTAMP)
    @Column(name = "collected_at", nullable = false)
    var collectedAt: Instant = collectedAt
        protected set

    /** 다시 수집한 값으로 바꾼다. 생성일은 변하지 않으므로 이번에 받지 못했으면 기존 값을 둔다. */
    fun refresh(
        channelPublishedAt: Instant?,
        subscriberCount: Long?,
        collectedAt: Instant,
    ) {
        this.channelPublishedAt = channelPublishedAt ?: this.channelPublishedAt
        this.subscriberCount = subscriberCount
        this.collectedAt = collectedAt
    }
}
