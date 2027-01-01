package com.vidi.domain.analysis.service

import com.vidi.domain.youtube.entity.Comment
import com.vidi.domain.youtube.entity.Video
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import org.junit.jupiter.api.Test
import java.time.Instant

class CommonExpressionsTest {
    @Test
    fun `다른 계정도 쓴 연속 단어만 표시하고 겹친 구간은 합친다`() {
        underlined(
            comment("1", "a", "저도 이거 쓰고 진정됐어요!! 추천"),
            comment("2", "b", "와 이거 쓰고, 진정됐어요"),
        ) shouldContainExactly listOf("이거 쓰고 진정됐어요", "이거 쓰고, 진정됐어요")
    }

    @Test
    fun `떨어진 공통 표현은 따로 표시하고 이모지가 있어도 위치가 맞다`() {
        underlined(
            comment("1", "a", "😀 트러블 고민 많았는데 Glow Serum 최고"),
            comment("2", "b", "트러블 고민 끝 glow serum"),
        ) shouldContainExactly listOf("트러블 고민", "Glow Serum", "트러블 고민", "glow serum")
    }

    @Test
    fun `한 계정이 되풀이한 표현과 한 단어만 같은 표현은 표시하지 않는다`() {
        underlined(
            comment("1", "a", "이거 쓰고 진정됐어요"),
            comment("2", "a", "이거 쓰고 진정됐어요"),
            comment("3", "b", "저는 진정됐어요"),
        ).shouldBeEmpty()
    }

    @Test
    fun `작성자를 모르는 댓글은 다른 계정의 근거로 쓰지 않는다`() {
        underlined(
            comment("1", "a", "이거 쓰고 진정"),
            comment("2", null, "이거 쓰고 진정"),
        ) shouldContainExactly listOf("이거 쓰고 진정")
    }

    private fun underlined(vararg comments: Comment): List<String> {
        val ranges = findCommonExpressions(comments.toList())
        return comments.flatMap { comment ->
            ranges.getValue(comment.commentId).map { comment.content.substring(it.start, it.end) }
        }
    }

    private fun comment(
        id: String,
        author: String?,
        content: String,
    ) = Comment(
        commentId = id,
        video = Video("v", 1, "ch_uploader", "영상", AT, collectedAt = AT),
        authorChannelId = author,
        content = content,
        publishedAt = AT,
        collectedAt = AT,
    )

    private companion object {
        val AT: Instant = Instant.parse("2026-11-01T00:00:00Z")
    }
}
