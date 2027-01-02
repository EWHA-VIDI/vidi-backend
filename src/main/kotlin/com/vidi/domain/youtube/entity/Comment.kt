package com.vidi.domain.youtube.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.FetchType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.time.Instant

/**
 * 수집한 유튜브 댓글. ID는 가명 댓글 ID이고, 답글이면 parentCommentId에 최상위 댓글 ID를 둔다.
 * 작성자 정보가 없는 댓글은 authorChannelId가 null이다.
 *
 * 수집 데이터의 컬럼을 그대로 받는 생성자라 LongParameterList를 이 클래스에서만 끈다.
 */
@Suppress("LongParameterList")
@Entity
@Table(name = "comment")
class Comment(
    commentId: String,
    video: Video,
    authorChannelId: String?,
    parentCommentId: String? = null,
    content: String,
    likeCount: Int = 0,
    publishedAt: Instant,
    collectedAt: Instant,
) {
    @Id
    @Column(name = "comment_id", length = 67)
    var commentId: String = commentId
        protected set

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "video_id", nullable = false)
    var video: Video = video
        protected set

    @Column(name = "author_channel_id", length = 67)
    var authorChannelId: String? = authorChannelId
        protected set

    @Column(name = "parent_comment_id", length = 67)
    var parentCommentId: String? = parentCommentId
        protected set

    @Column(name = "content", nullable = false, columnDefinition = "TEXT")
    var content: String = content
        protected set

    @Column(name = "like_count", nullable = false)
    var likeCount: Int = likeCount
        protected set

    @JdbcTypeCode(SqlTypes.TIMESTAMP)
    @Column(name = "published_at", nullable = false)
    var publishedAt: Instant = publishedAt
        protected set

    @JdbcTypeCode(SqlTypes.TIMESTAMP)
    @Column(name = "collected_at", nullable = false)
    var collectedAt: Instant = collectedAt
        protected set

    /** 다시 수집한 값으로 바꾼다. */
    fun refresh(
        content: String,
        likeCount: Int?,
        collectedAt: Instant,
    ) {
        this.content = content
        this.likeCount = likeCount ?: this.likeCount
        this.collectedAt = collectedAt
    }
}
