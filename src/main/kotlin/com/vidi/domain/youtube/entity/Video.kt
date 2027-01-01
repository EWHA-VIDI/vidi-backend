package com.vidi.domain.youtube.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.time.Instant

/**
 * 수집한 유튜브 영상.
 *
 * 수집 데이터의 컬럼을 그대로 받는 생성자라 LongParameterList를 이 클래스에서만 끈다.
 */
@Suppress("LongParameterList")
@Entity
@Table(name = "video")
class Video(
    videoId: String,
    topicId: Long,
    uploaderChannelId: String,
    title: String,
    publishedAt: Instant,
    commentCount: Int? = null,
    collectedAt: Instant,
) {
    @Id
    @Column(name = "video_id", length = 20)
    var videoId: String = videoId
        protected set

    @Column(name = "topic_id", nullable = false)
    var topicId: Long = topicId
        protected set

    @Column(name = "uploader_channel_id", nullable = false, length = 67)
    var uploaderChannelId: String = uploaderChannelId
        protected set

    @Column(name = "title", nullable = false, length = 255)
    var title: String = title
        protected set

    @JdbcTypeCode(SqlTypes.TIMESTAMP)
    @Column(name = "published_at", nullable = false)
    var publishedAt: Instant = publishedAt
        protected set

    @Column(name = "comment_count")
    var commentCount: Int? = commentCount
        protected set

    @JdbcTypeCode(SqlTypes.TIMESTAMP)
    @Column(name = "collected_at", nullable = false)
    var collectedAt: Instant = collectedAt
        protected set

    /** 다시 수집한 값으로 바꾼다. 처음 수집한 주제는 그대로 둔다. */
    fun refresh(
        title: String,
        commentCount: Int?,
        collectedAt: Instant,
    ) {
        this.title = title
        this.commentCount = commentCount
        this.collectedAt = collectedAt
    }
}
