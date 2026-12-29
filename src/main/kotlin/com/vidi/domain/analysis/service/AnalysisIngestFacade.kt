package com.vidi.domain.analysis.service

import com.vidi.domain.analysis.dto.AnalysisResult
import com.vidi.domain.product.service.ProductCommandService
import com.vidi.domain.product.service.TopicQueryService
import com.vidi.domain.review.service.ReviewCommandService
import com.vidi.domain.youtube.service.YoutubeCommandService
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/**
 * 분석 결과를 여러 도메인에 한 트랜잭션으로 적재한다. 하나라도 실패하면 모두 되돌린다.
 */
@Service
class AnalysisIngestFacade(
    private val topicQueryService: TopicQueryService,
    private val productCommandService: ProductCommandService,
    private val youtubeCommandService: YoutubeCommandService,
    private val analysisCommandService: AnalysisCommandService,
    private val reviewCommandService: ReviewCommandService,
) {
    /** @return 적재한 후보 수 */
    @Transactional
    fun ingest(result: AnalysisResult): Int {
        val topicId = result.manifest.topicId
        val productIds =
            productCommandService.getOrCreateIds(
                categoryId = topicQueryService.getCategoryId(topicId),
                names = result.candidates.candidates.associate { it.productId to it.productName },
            )
        youtubeCommandService.saveCollected(topicId, result.rows)
        val clusterIds = analysisCommandService.saveResult(result, productIds)
        reviewCommandService.openReviews(clusterIds)
        return clusterIds.size
    }
}
