package com.vidi.domain.analysis.service

import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import tools.jackson.module.kotlin.jacksonObjectMapper

class RelatedLawTableTest {
    private val laws = RelatedLawTable(jacksonObjectMapper()).laws

    @Test
    fun `트러블이 치료됐다는 표현은 화장품법 제13조 제1항 제1호에 연결하고 피부과 치료 중은 제외한다`() {
        val matched = laws.rules.filter { it.find("트러블이 치료됐어요") != null }

        matched.map { "${it.law.name} ${it.law.article}" } shouldBe listOf("화장품법 제13조 제1항 제1호")
        laws.rules.mapNotNull { it.find("피부과 치료 중이라") } shouldBe emptyList()
    }

    @Test
    fun `의약품 오인 표현은 고민이 없어졌다는 문장만 찾는다`() {
        check(
            "의약품 오인 표현",
            "여드름이 없어졌어요" to "여드름이 없어졌어요",
            "이거 쓰고 좁쌀 싹 사라졌음ㅋㅋ" to "좁쌀 싹 사라졌음",
            "피부과 치료 중이에요. 근데 이걸로 트러블 사라졌어요" to "트러블 사라졌어요",
            "안 없어지던 여드름이 없어졌어요" to "여드름이 없어졌어요",
            "피부과에서 여드름이 치료됐어요" to null,
            "여드름 치료 받고 없어졌어요" to null,
            "트러블이 안 없어져요" to null,
            "트러블이 없어졌으면 좋겠어요" to null,
            "여드름 없어졌나요" to null,
            "여드름 없어졌어요?" to null,
            "여드름이 고민이에요. 건조함은 사라졌어요" to null,
            "트러블이 진정됐어요" to null,
        )
    }

    @Test
    fun `직접 구매 주장은 부정하거나 묻는 문장을 뺀다`() {
        check(
            "직접 구매 주장",
            "내돈내산이에요" to "내돈내산이에요",
            "내 돈 내 산 후기" to "내 돈 내 산",
            "제 돈 주고 샀어요" to "제 돈 주고 샀어요",
            "내돈내산 아니에요" to null,
            "내돈내산이 아니라 협찬이래요" to null,
            "내돈내산인가요" to null,
            "내돈내산이에요?" to null,
        )
    }

    private fun check(
        type: String,
        vararg cases: Pair<String, String?>,
    ) {
        val rule = laws.rules.single { it.type == type }
        cases.forEach { (text, expected) -> withClue(text) { rule.find(text) shouldBe expected } }
    }
}
