package com.vidi.domain.analysis.service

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

    /** 댓글에서 처음 일치한 표현. 제외 규칙에 걸린 문장은 건너뛴다. */
    fun find(text: String): String? =
        SENTENCE
            .findAll(text)
            .map { it.value }
            .filterNot { exclusionRegex?.containsMatchIn(it) ?: false }
            .firstNotNullOfOrNull { patternRegex.find(it)?.value }

    private companion object {
        // 물음표를 패턴에서 볼 수 있게 문장 부호까지 한 문장으로 자른다.
        val SENTENCE = Regex("[^.!?\\n]+[.!?]*")
    }
}

data class RelatedLaws(
    val commonLaws: List<LawResponse>,
    val rules: List<RelatedLawRule>,
)

/** 표현 패턴과 법령 참조 표. 파일이나 정규식이 잘못되면 앱이 뜨지 않도록 시작할 때 읽는다. */
@Component
class RelatedLawTable(
    objectMapper: ObjectMapper,
) {
    val laws: RelatedLaws = ClassPathResource("law/related-laws.json").inputStream.use { objectMapper.readValue(it) }
}
