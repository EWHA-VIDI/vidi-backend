package com.vidi.domain.review.service

import com.vidi.domain.analysis.service.ClusterQueryService
import com.vidi.domain.member.service.MemberQueryService
import com.vidi.domain.product.service.ProductQueryService
import com.vidi.domain.review.dto.ReviewDecision
import com.vidi.domain.review.dto.ReviewHistoryResponse
import com.vidi.domain.review.repository.CandidateReviewRepository
import com.vidi.global.error.BusinessException
import com.vidi.global.error.ErrorCode
import com.vidi.global.response.ErrorResponse.FieldError
import com.vidi.global.response.PageResponse
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@Service
@Transactional(readOnly = true)
class ReviewHistoryQueryService(
    private val candidateReviewRepository: CandidateReviewRepository,
    private val clusterQueryService: ClusterQueryService,
    private val productQueryService: ProductQueryService,
    private val memberQueryService: MemberQueryService,
) {
    /** @param from 검토일 시작, [to] 검토일 끝. 둘 다 그날을 포함하는 한국 날짜다. */
    fun getHistory(
        decision: ReviewDecision?,
        from: LocalDate?,
        to: LocalDate?,
        pageable: Pageable,
    ): PageResponse<ReviewHistoryResponse> {
        validatePeriod(from, to)
        val reviews =
            candidateReviewRepository.findProcessed(
                status = decision?.entityStatus,
                from = from?.let(::startOfDay),
                until = to?.plusDays(1)?.let(::startOfDay),
                pageable = pageable,
            )
        val clusters = clusterQueryService.getClusters(reviews.content.map { it.clusterId })
        val productNames = productQueryService.getNames(clusters.values.map { it.productId })
        val reviewerNames = memberQueryService.getNames(reviews.content.mapNotNull { it.processorId })
        return PageResponse.from(reviews) { review ->
            ReviewHistoryResponse(
                reviewId = review.id,
                candidateId = review.clusterId,
                productName = productNames.getValue(clusters.getValue(review.clusterId).productId),
                decision = checkNotNull(ReviewDecision.from(review.status)) { "처리하지 않은 검토다: ${review.id}" },
                comment = review.reason.orEmpty(),
                reviewerName =
                    reviewerNames.getValue(
                        checkNotNull(review.processorId) { "처리한 검토에 처리자가 없다: ${review.id}" },
                    ),
                reviewedAt = checkNotNull(review.processedAt) { "처리한 검토에 처리 시각이 없다: ${review.id}" },
            )
        }
    }

    private fun validatePeriod(
        from: LocalDate?,
        to: LocalDate?,
    ) {
        // LocalDate는 +999999999-12-31도 받지만 UTC로 바꾸거나 DB에 넘길 때 예외가 난다.
        val errors =
            listOf("from" to from, "to" to to)
                .filter { (_, date) -> date != null && date.year !in 1..MAX_YEAR }
                .map { (field, _) -> FieldError(field, "연도는 0001~9999여야 합니다.") }
                .ifEmpty {
                    if (from != null && to != null && from > to) {
                        listOf(FieldError("to", "검토일 끝은 시작보다 빠를 수 없습니다."))
                    } else {
                        emptyList()
                    }
                }
        if (errors.isNotEmpty()) throw BusinessException(ErrorCode.INVALID_INPUT, errors)
    }

    private fun startOfDay(date: LocalDate): Instant = date.atStartOfDay(DISPLAY_ZONE).toInstant()

    private companion object {
        const val MAX_YEAR = 9999
        val DISPLAY_ZONE: ZoneId = ZoneId.of("Asia/Seoul")
    }
}
