package com.vidi.domain.analysis.service

import com.vidi.domain.youtube.entity.Comment

private const val ALPHABET_SIZE = 26

/** 채널 ID별 라벨. 군집에서 먼저 댓글을 단 계정부터 계정 A, 계정 B로 붙여 탭과 페이지가 달라도 같다. */
internal fun accountLabels(comments: List<Comment>): Map<String, String> =
    comments
        .sortedWith(compareBy<Comment> { it.publishedAt }.thenBy { it.commentId })
        .mapNotNull { it.authorChannelId }
        .distinct()
        .withIndex()
        .associate { (index, channelId) -> channelId to "계정 ${alphabetLabel(index)}" }

/** 0부터 A, B, …, Z, AA, AB 순서. */
private fun alphabetLabel(index: Int): String =
    generateSequence(index) { it / ALPHABET_SIZE - 1 }
        .takeWhile { it >= 0 }
        .map { 'A' + it % ALPHABET_SIZE }
        .joinToString("")
        .reversed()
