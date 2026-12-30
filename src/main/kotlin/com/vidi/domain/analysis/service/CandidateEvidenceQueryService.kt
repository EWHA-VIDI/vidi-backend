package com.vidi.domain.analysis.service

import com.vidi.domain.analysis.dto.AccountEvidenceItemResponse
import com.vidi.domain.analysis.dto.AccountEvidenceResponse
import com.vidi.domain.analysis.dto.CommentEvidenceItemResponse
import com.vidi.domain.analysis.dto.CommentEvidenceResponse
import com.vidi.domain.analysis.dto.TimeBucketResponse
import com.vidi.domain.analysis.dto.TimelineEvidenceResponse
import com.vidi.domain.analysis.repository.ClusterMemberRepository
import com.vidi.domain.analysis.repository.ProductMentionRepository
import com.vidi.domain.youtube.entity.Comment
import com.vidi.domain.youtube.service.ChannelAccountQueryService
import com.vidi.domain.youtube.service.CommentQueryService
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Duration

/**
 * 증거 상세의 댓글·시간·계정 탭.
 *
 * 라벨과 공통 표현은 군집 전체를 봐야 정해지므로 군집 댓글을 모두 읽은 뒤 페이지를 자른다.
 * 채널 ID는 계정을 구분할 때만 쓰고 응답에는 군집 안 라벨만 넣는다.
 */
@Service
@Transactional(readOnly = true)
class CandidateEvidenceQueryService(
    private val accessQueryService: CandidateEvidenceAccessQueryService,
    private val clusterMemberRepository: ClusterMemberRepository,
    private val productMentionRepository: ProductMentionRepository,
    private val commentQueryService: CommentQueryService,
    private val channelAccountQueryService: ChannelAccountQueryService,
    private val relatedLawTable: RelatedLawTable,
) {
    fun getComments(
        viewer: EvidenceViewer,
        candidateId: Long,
        pageable: Pageable,
    ): CommentEvidenceResponse {
        val candidate = accessQueryService.getViewable(viewer, candidateId)
        val comments = clusterComments(candidateId)
        val accountLabels = accountLabels(comments)
        val videoLabels = rankVideos(comments).associate { it.video.videoId to it.label }
        val commonExpressions = findCommonExpressions(comments)
        val sorted = comments.sortedWith(compareBy<Comment> { it.afterUpload() }.thenBy { it.commentId })
        return CommentEvidenceResponse(
            candidateId = candidateId,
            productName = candidate.productName,
            viewerName = candidate.viewerName,
            content =
                sorted.slice(pageable).map {
                    CommentEvidenceItemResponse(
                        commentId = it.commentId,
                        accountLabel = accountLabels[it.authorChannelId],
                        videoLabel = videoLabels.getValue(it.video.videoId),
                        minutesAfterUpload = it.afterUpload().toMinutes(),
                        similarity = null,
                        text = it.content,
                        commonExpressions = commonExpressions.getValue(it.commentId),
                        lawExpressions = relatedLawTable.laws.findExpressions(it.content),
                    )
                },
            page = pageable.pageNumber,
            size = pageable.pageSize,
            hasNext = sorted.hasNext(pageable),
        )
    }

    fun getTimeline(
        viewer: EvidenceViewer,
        candidateId: Long,
    ): TimelineEvidenceResponse {
        val candidate = accessQueryService.getViewable(viewer, candidateId)
        val elapsed = clusterComments(candidateId).map { it.afterUpload() }
        val baseline = productMentionRepository.countOrdinaryComments(candidate.cluster.productId, EARLY_WINDOW.seconds)
        return TimelineEvidenceResponse(
            candidateId = candidateId,
            productName = candidate.productName,
            viewerName = candidate.viewerName,
            bucketHours = BUCKET_HOURS,
            buckets =
                elapsed
                    .groupingBy { it.toHours() / BUCKET_HOURS * BUCKET_HOURS }
                    .eachCount()
                    .toSortedMap()
                    .map { (fromHour, count) -> TimeBucketResponse(fromHour, count) },
            earlyWindowHours = EARLY_WINDOW.toHours(),
            earlyShare = share(elapsed.count { it <= EARLY_WINDOW }.toLong(), elapsed.size.toLong()),
            baselineEarlyShare = share(baseline.early, baseline.total),
        )
    }

    fun getAccounts(
        viewer: EvidenceViewer,
        candidateId: Long,
        pageable: Pageable,
    ): AccountEvidenceResponse {
        val candidate = accessQueryService.getViewable(viewer, candidateId)
        val comments = clusterComments(candidateId)
        val commentsByAccount = comments.groupBy { it.authorChannelId }
        // accountLabels가 라벨 순서라서, 댓글 수가 같으면 라벨 순서가 유지된다.
        val accounts =
            accountLabels(comments)
                .map { (channelId, label) -> Triple(channelId, label, commentsByAccount.getValue(channelId)) }
                .sortedByDescending { (_, _, accountComments) -> accountComments.size }
        val page = accounts.slice(pageable)
        val createdAt = channelAccountQueryService.getPublishedAt(page.map { it.first })
        return AccountEvidenceResponse(
            candidateId = candidateId,
            productName = candidate.productName,
            viewerName = candidate.viewerName,
            content =
                page.map { (channelId, label, accountComments) ->
                    val firstCommentAt = accountComments.minOf { it.publishedAt }
                    AccountEvidenceItemResponse(
                        accountLabel = label,
                        accountAgeDays = createdAt[channelId]?.let { Duration.between(it, firstCommentAt).toDays() },
                        commentCount = accountComments.size,
                        videoCount = accountComments.map { it.video.videoId }.toSet().size,
                    )
                },
            page = pageable.pageNumber,
            size = pageable.pageSize,
            hasNext = accounts.hasNext(pageable),
        )
    }

    private fun clusterComments(clusterId: Long): List<Comment> =
        commentQueryService.getCommentsWithVideo(
            clusterMemberRepository.findAllByClusterId(clusterId).map { it.commentId },
        )

    // 최초 공개 영상은 게시 전에 댓글이 달릴 수 있어 0보다 작으면 0으로 본다.
    private fun Comment.afterUpload(): Duration = maxOf(Duration.between(video.publishedAt, publishedAt), Duration.ZERO)

    private fun share(
        count: Long,
        total: Long,
    ): BigDecimal? {
        if (total == 0L) return null
        return BigDecimal(count).divide(BigDecimal(total), SHARE_SCALE, RoundingMode.HALF_UP)
    }

    private fun <T> List<T>.slice(pageable: Pageable): List<T> {
        if (pageable.offset >= size) return emptyList()
        return drop(pageable.offset.toInt()).take(pageable.pageSize)
    }

    private fun List<*>.hasNext(pageable: Pageable): Boolean = pageable.offset + pageable.pageSize < size

    private companion object {
        const val BUCKET_HOURS = 1L
        const val SHARE_SCALE = 2

        // 탐지기의 early_hours와 같은 값이다.
        val EARLY_WINDOW: Duration = Duration.ofHours(6)
    }
}
