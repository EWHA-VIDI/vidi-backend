package com.vidi.domain.analysis.dto

import java.math.BigDecimal
import java.math.RoundingMode

private const val MAX_SCORE = 100

/** 0~1로 저장한 점수를 화면에 쓰는 0~100 정수로 바꾼다. */
fun BigDecimal.toDisplayScore(): Int =
    multiply(BigDecimal(MAX_SCORE))
        .setScale(0, RoundingMode.HALF_UP)
        .toInt()
        .coerceIn(0, MAX_SCORE)
