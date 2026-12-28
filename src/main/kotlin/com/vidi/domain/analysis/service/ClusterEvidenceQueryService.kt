package com.vidi.domain.analysis.service

import com.vidi.domain.analysis.dto.ClusterEvidenceResponse
import com.vidi.domain.analysis.dto.ClusterGraphResponse
import com.vidi.domain.analysis.dto.ClusterSignalsResponse
import com.vidi.domain.analysis.dto.GraphVideoResponse
import com.vidi.domain.analysis.dto.SignalResponse
import com.vidi.domain.analysis.dto.toDisplayScore
import com.vidi.domain.analysis.entity.SignalType
import com.vidi.domain.analysis.repository.ClusterMemberRepository
import com.vidi.domain.analysis.repository.ClusterSignalRepository
import com.vidi.domain.youtube.entity.Comment
import com.vidi.domain.youtube.service.CommentQueryService
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Duration

/**
 * 군집의 신호별 점수, 수치 근거, 관계 그래프. 조사관과 관리자 후보 상세가 같은 구조로 쓴다.
 *
 * 근거 문장은 저장하지 않으므로 군집 댓글에서 센다. 채널 ID는 개수를 셀 때만 쓰고 응답에 넣지 않는다.
 */
@Service
@Transactional(readOnly = true)
class ClusterEvidenceQueryService(
    private val clusterSignalRepository: ClusterSignalRepository,
    private val clusterMemberRepository: ClusterMemberRepository,
    private val commentQueryService: CommentQueryService,
) {
    fun getEvidence(clusterId: Long): ClusterEvidenceResponse {
        val commentIds = clusterMemberRepository.findAllByClusterId(clusterId).map { it.commentId }
        val comments = commentQueryService.getCommentsWithVideo(commentIds)
        return ClusterEvidenceResponse(signals = signals(clusterId, comments), graph = graph(comments))
    }

    private fun signals(
        clusterId: Long,
        comments: List<Comment>,
    ): ClusterSignalsResponse {
        val scores =
            clusterSignalRepository
                .findAllByClusterId(clusterId)
                .associate { it.signalType to it.signalValue.toDisplayScore() }
        // 탐지기의 계정 점수는 여러 영상에 반복 등장한 계정 비율이라 CROSS_VIDEO만 쓴다.
        // 계정 생성일(ACCOUNT_FRESHNESS)은 오탐 위험이 커서 계정 점수로 보여주지 않는다.
        return ClusterSignalsResponse(
            account = SignalResponse(scores[SignalType.CROSS_VIDEO], accountEvidences(comments)),
            sentence = SignalResponse(scores[SignalType.TEXT_SIMILARITY], sentenceEvidences(comments)),
            time = SignalResponse(scores[SignalType.TIME_SYNC], timeEvidences(comments)),
        )
    }

    private fun accountEvidences(comments: List<Comment>): List<String> {
        val repeatedVideos =
            comments
                .filter { it.authorChannelId != null }
                .groupBy({ it.authorChannelId }, { it.video.videoId })
                .values
                .map { it.toSet() }
                .filter { it.size >= REPEAT_MIN_VIDEOS }
        if (repeatedVideos.isEmpty()) return emptyList()
        val videoCount = repeatedVideos.flatten().toSet().size
        return listOf("같은 계정 ${repeatedVideos.size}개가 영상 ${videoCount}개에 반복 등장")
    }

    private fun sentenceEvidences(comments: List<Comment>): List<String> =
        if (comments.isEmpty()) emptyList() else listOf("구조가 닮은 댓글 ${comments.size}건")

    private fun timeEvidences(comments: List<Comment>): List<String> {
        val count = comments.count { Duration.between(it.video.publishedAt, it.publishedAt) <= EARLY_WINDOW }
        return if (count == 0) emptyList() else listOf("업로드 후 ${EARLY_WINDOW.toMinutes()}분 내 제품 언급 ${count}건")
    }

    private fun graph(comments: List<Comment>): ClusterGraphResponse {
        val videos =
            comments
                .groupBy { it.video.videoId }
                .map { (videoId, videoComments) ->
                    val accountCount = videoComments.mapNotNull { it.authorChannelId }.toSet().size
                    Triple(videoId, videoComments.first().video.title, accountCount)
                }.sortedWith(compareByDescending<Triple<String, String, Int>> { it.third }.thenBy { it.first })
        return ClusterGraphResponse(
            videos =
                videos.take(GRAPH_VIDEO_LIMIT).mapIndexed { index, (videoId, title, accountCount) ->
                    GraphVideoResponse("V${index + 1}", videoId, title, accountCount)
                },
            moreVideoCount = (videos.size - GRAPH_VIDEO_LIMIT).coerceAtLeast(0),
        )
    }

    private companion object {
        const val REPEAT_MIN_VIDEOS = 2
        const val GRAPH_VIDEO_LIMIT = 6
        val EARLY_WINDOW: Duration = Duration.ofMinutes(30)
    }
}
