package com.vidi.domain.analysis.repository

/** 의심 군집에 들지 않은 댓글 수(total)와 그중 업로드 직후 구간에 달린 댓글 수(early). */
data class OrdinaryCommentCount(
    val total: Long,
    val early: Long,
)
