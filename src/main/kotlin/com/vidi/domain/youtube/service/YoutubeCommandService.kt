package com.vidi.domain.youtube.service

import com.vidi.domain.youtube.dto.CollectedChannel
import com.vidi.domain.youtube.dto.CollectedComment
import com.vidi.domain.youtube.dto.CollectedRows
import com.vidi.domain.youtube.dto.CollectedVideo
import com.vidi.domain.youtube.entity.ChannelAccount
import com.vidi.domain.youtube.entity.Comment
import com.vidi.domain.youtube.entity.Video
import com.vidi.domain.youtube.repository.ChannelAccountRepository
import com.vidi.domain.youtube.repository.CommentRepository
import com.vidi.domain.youtube.repository.VideoRepository
import jakarta.persistence.EntityManager
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class YoutubeCommandService(
    private val channelAccountRepository: ChannelAccountRepository,
    private val videoRepository: VideoRepository,
    private val commentRepository: CommentRepository,
    private val entityManager: EntityManager,
) {
    /**
     * 수집 데이터를 저장한다. 이미 있는 행은 더 늦게 수집한 값일 때만 바꾼다.
     *
     * 새 행은 persist로 넣는다. ID를 직접 정하는 엔티티라 save를 쓰면 행마다 조회가 한 번씩 더 나간다.
     */
    @Transactional
    fun saveCollected(
        topicId: Long,
        rows: CollectedRows,
    ) {
        saveChannels(rows.channels)
        saveComments(rows.comments, saveVideos(topicId, rows.videos))
    }

    private fun saveChannels(rows: List<CollectedChannel>) {
        val existing = channelAccountRepository.findAllById(rows.map { it.channelId }).associateBy { it.channelId }
        val created = mutableListOf<ChannelAccount>()
        rows.forEach { row ->
            val channel = existing[row.channelId]
            if (channel == null) {
                created +=
                    ChannelAccount(
                        channelId = row.channelId,
                        channelPublishedAt = row.publishedAt,
                        subscriberCount = row.subscriberCount,
                        collectedAt = row.collectedAt,
                    )
            } else if (row.collectedAt > channel.collectedAt) {
                channel.refresh(row.publishedAt, row.subscriberCount, row.collectedAt)
            }
        }
        created.forEach(entityManager::persist)
    }

    private fun saveVideos(
        topicId: Long,
        rows: List<CollectedVideo>,
    ): Map<String, Video> {
        val existing = videoRepository.findAllById(rows.map { it.videoId }).associateBy { it.videoId }
        val created = mutableListOf<Video>()
        rows.forEach { row ->
            val video = existing[row.videoId]
            if (video == null) {
                created +=
                    Video(
                        videoId = row.videoId,
                        topicId = topicId,
                        uploaderChannelId = row.uploaderChannelId,
                        title = row.title,
                        publishedAt = row.publishedAt,
                        commentCount = row.commentCount,
                        collectedAt = row.collectedAt,
                    )
            } else if (row.collectedAt > video.collectedAt) {
                video.refresh(row.title, row.commentCount, row.collectedAt)
            }
        }
        created.forEach(entityManager::persist)
        return existing + created.associateBy { it.videoId }
    }

    private fun saveComments(
        rows: List<CollectedComment>,
        videos: Map<String, Video>,
    ) {
        val existing = commentRepository.findAllById(rows.map { it.commentId }).associateBy { it.commentId }
        val created = mutableListOf<Comment>()
        rows.forEach { row ->
            val comment = existing[row.commentId]
            // like_count는 NOT NULL이라 모르는 값(null)은 0으로 둔다.
            val likeCount = row.likeCount ?: 0
            if (comment == null) {
                created +=
                    Comment(
                        commentId = row.commentId,
                        video = videos.getValue(row.videoId),
                        authorChannelId = row.authorChannelId,
                        parentCommentId = row.parentCommentId,
                        content = row.text,
                        likeCount = likeCount,
                        publishedAt = row.publishedAt,
                        collectedAt = row.collectedAt,
                    )
            } else if (row.collectedAt > comment.collectedAt) {
                comment.refresh(row.text, likeCount, row.collectedAt)
            }
        }
        created.forEach(entityManager::persist)
    }
}
