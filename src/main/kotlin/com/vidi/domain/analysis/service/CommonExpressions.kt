package com.vidi.domain.analysis.service

import com.vidi.domain.analysis.dto.TextRangeResponse
import com.vidi.domain.youtube.entity.Comment

private const val MIN_WORDS = 2
private val WORD = Regex("[\\p{L}\\p{N}]+")

/**
 * 댓글 ID별 공통 표현 위치. 같은 군집의 다른 계정 댓글에도 똑같이 나온, 연속한 두 단어 이상을 공통 표현으로 본다.
 *
 * 문장부호와 대소문자 차이는 무시한다. 한 계정이 되풀이한 표현은 세지 않고, 작성자를 모르는 댓글은 다른 계정의 근거로 쓰지 않는다.
 */
internal fun findCommonExpressions(comments: List<Comment>): Map<String, List<TextRangeResponse>> {
    val phrases = comments.associate { it.commentId to phrases(it.content) }
    val authorsByPhrase = mutableMapOf<List<String>, MutableSet<String>>()
    comments.forEach { comment ->
        val author = comment.authorChannelId ?: return@forEach
        phrases.getValue(comment.commentId).forEach { (words, _) ->
            authorsByPhrase.getOrPut(words) { mutableSetOf() } += author
        }
    }
    return comments.associate { comment ->
        val shared =
            phrases
                .getValue(comment.commentId)
                .filter { (words, _) -> authorsByPhrase[words].orEmpty().any { it != comment.authorChannelId } }
                .map { it.second }
        comment.commentId to merge(shared)
    }
}

private fun phrases(text: String): List<Pair<List<String>, TextRangeResponse>> =
    WORD.findAll(text).toList().windowed(MIN_WORDS).map { words ->
        words.map { it.value.lowercase() } to TextRangeResponse(words.first().range.first, words.last().range.last + 1)
    }

/** 시작 위치 순서로 받은 구간 가운데 겹치는 것을 하나로 합친다. */
private fun merge(ranges: List<TextRangeResponse>): List<TextRangeResponse> =
    ranges.fold(emptyList()) { merged, range ->
        val last = merged.lastOrNull()
        if (last != null && range.start < last.end) {
            merged.dropLast(1) + TextRangeResponse(last.start, range.end)
        } else {
            merged + range
        }
    }
