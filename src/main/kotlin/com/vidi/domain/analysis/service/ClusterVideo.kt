package com.vidi.domain.analysis.service

import com.vidi.domain.youtube.entity.Comment
import com.vidi.domain.youtube.entity.Video

/** 군집 댓글이 달린 영상. label은 관계 그래프와 증거 상세가 같은 값을 쓴다. */
internal data class ClusterVideo(
    val label: String,
    val video: Video,
    val accountCount: Int,
)

/** 군집 댓글이 달린 영상을 계정 수 내림차순으로 정렬하고 V1부터 라벨을 붙인다. */
internal fun rankVideos(comments: List<Comment>): List<ClusterVideo> =
    comments
        .groupBy { it.video.videoId }
        .values
        .map { videoComments ->
            videoComments.first().video to videoComments.mapNotNull { it.authorChannelId }.toSet().size
        }.sortedWith(compareByDescending<Pair<Video, Int>> { it.second }.thenBy { it.first.videoId })
        .mapIndexed { index, (video, accountCount) -> ClusterVideo("V${index + 1}", video, accountCount) }
