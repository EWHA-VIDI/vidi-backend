package com.vidi.domain.youtube.dto

import java.time.Instant

/**
 * 파이프라인이 만든 영상·채널·댓글 행. 형식은 vidi-data의 증거 JSON v1 `rows.json`을 따른다.
 */
data class CollectedRows(
    val schemaVersion: String,
    val runId: String,
    val videos: List<CollectedVideo>,
    val channels: List<CollectedChannel>,
    val comments: List<CollectedComment>,
)

data class CollectedVideo(
    val videoId: String,
    val uploaderChannelId: String,
    val title: String,
    val publishedAt: Instant,
    val commentCount: Int?,
    val collectedAt: Instant,
)

data class CollectedChannel(
    val channelId: String,
    val publishedAt: Instant?,
    val subscriberCount: Long?,
    val collectedAt: Instant,
)

data class CollectedComment(
    val commentId: String,
    val videoId: String,
    val authorChannelId: String?,
    val parentCommentId: String?,
    val text: String,
    val likeCount: Int?,
    val publishedAt: Instant,
    val collectedAt: Instant,
)
