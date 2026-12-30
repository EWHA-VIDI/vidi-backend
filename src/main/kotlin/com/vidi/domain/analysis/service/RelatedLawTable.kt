package com.vidi.domain.analysis.service

import com.vidi.domain.analysis.dto.CommonLawResponse
import com.vidi.domain.analysis.dto.LawExpressionRangeResponse
import com.vidi.domain.analysis.dto.LawResponse
import org.springframework.core.io.ClassPathResource
import org.springframework.stereotype.Component
import tools.jackson.databind.ObjectMapper
import tools.jackson.module.kotlin.readValue

/** 표현 유형 하나의 패턴, 제외 규칙, 연결된 조항. */
data class RelatedLawRule(
    val type: String,
    val pattern: String,
    val exclusion: String?,
    val law: LawResponse,
) {
    private val patternRegex = Regex(pattern)
    private val exclusionRegex = exclusion?.let(::Regex)

    /** 댓글에서 처음 일치한 표현. */
    fun find(text: String): String? = findRanges(text).firstOrNull()?.let(text::substring)

    /** 댓글에서 일치한 모든 표현의 위치. 제외 규칙에 걸린 문장은 건너뛴다. */
    fun findRanges(text: String): Sequence<IntRange> =
        SENTENCE
            .findAll(text)
            .filterNot { exclusionRegex?.containsMatchIn(it.value) ?: false }
            .flatMap { sentence ->
                val offset = sentence.range.first
                patternRegex.findAll(sentence.value).map { it.range.first + offset..it.range.last + offset }
            }

    private companion object {
        // 물음표를 패턴에서 볼 수 있게 문장 부호까지 한 문장으로 자른다.
        val SENTENCE = Regex("[^.!?\\n]+[.!?]*")
    }
}

data class RelatedLaws(
    val commonLaws: List<CommonLawResponse>,
    val rules: List<RelatedLawRule>,
) {
    /** 댓글에서 관련 법령이 있는 표현의 위치. 겹치면 먼저 시작하고 더 긴 표현만 남긴다. */
    fun findExpressions(text: String): List<LawExpressionRangeResponse> =
        rules
            .flatMap { rule ->
                rule.findRanges(text).map { LawExpressionRangeResponse(it.first, it.last + 1, rule.type) }
            }.sortedWith(compareBy<LawExpressionRangeResponse> { it.start }.thenByDescending { it.end })
            .fold(emptyList()) { kept, next ->
                if (kept.isEmpty() || kept.last().end <= next.start) kept + next else kept
            }
}

/** 표현 패턴과 법령 참조 표. 파일이나 정규식이 잘못되면 앱이 뜨지 않도록 시작할 때 읽는다. */
@Component
class RelatedLawTable(
    objectMapper: ObjectMapper,
) {
    val laws: RelatedLaws = ClassPathResource("law/related-laws.json").inputStream.use { objectMapper.readValue(it) }
}
