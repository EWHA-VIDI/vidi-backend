package com.vidi.domain.analysis.dto

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import java.math.BigDecimal

class ClusterScoreTest {
    @Test
    fun `0에서 1 사이 점수를 반올림해 0에서 100 사이 정수로 바꾼다`() {
        BigDecimal("0.0000").toDisplayScore() shouldBe 0
        BigDecimal("0.9249").toDisplayScore() shouldBe 92
        BigDecimal("0.9250").toDisplayScore() shouldBe 93
        BigDecimal("1.0000").toDisplayScore() shouldBe 100
    }

    @Test
    fun `범위를 벗어난 값은 0과 100으로 맞춘다`() {
        BigDecimal("-0.2000").toDisplayScore() shouldBe 0
        BigDecimal("1.5000").toDisplayScore() shouldBe 100
    }
}
