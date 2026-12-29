package com.vidi.domain.analysis.service

import com.vidi.domain.analysis.dto.EvidenceViewLogResponse
import com.vidi.domain.analysis.dto.EvidenceViewLogSearchRequest
import com.vidi.domain.analysis.entity.EvidenceViewLog
import com.vidi.domain.analysis.entity.EvidenceViewType
import com.vidi.domain.analysis.entity.SuspectCluster
import com.vidi.domain.analysis.repository.EvidenceViewLogRepository
import com.vidi.domain.member.service.MemberQueryService
import com.vidi.domain.product.service.ProductQueryService
import com.vidi.global.response.PageResponse
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.data.jpa.domain.Specification
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** 관리자가 보는 증거 열람 기록. */
@Service
@Transactional(readOnly = true)
class EvidenceViewLogQueryService(
    private val evidenceViewLogRepository: EvidenceViewLogRepository,
    private val memberQueryService: MemberQueryService,
    private val productQueryService: ProductQueryService,
) {
    fun getViewLogs(
        request: EvidenceViewLogSearchRequest,
        page: Int,
        size: Int,
    ): PageResponse<EvidenceViewLogResponse> {
        val conditions =
            listOfNotNull(
                request.viewerName
                    ?.trim()
                    ?.ifEmpty { null }
                    ?.let { viewedBy(memberQueryService.findIdsByName(it)) },
                request.from?.let { viewedFrom(it.startOfDay()) },
                request.to?.let { viewedBefore(it.plusDays(1).startOfDay()) },
                request.candidateId?.let(::ofCandidate),
                request.view?.let(::ofView),
            )
        val pageable = PageRequest.of(page, size, LATEST)
        val logs = evidenceViewLogRepository.findAll(Specification.allOf(conditions), pageable)
        val viewerNames = memberQueryService.getNames(logs.content.map { it.viewerId })
        val productNames = productQueryService.getNames(logs.content.map { it.cluster.productId })
        return PageResponse.from(logs) {
            EvidenceViewLogResponse(
                viewLogId = it.id,
                viewerId = it.viewerId,
                viewerName = viewerNames.getValue(it.viewerId),
                viewedAt = it.createdAt,
                candidateId = it.cluster.id,
                productName = productNames.getValue(it.cluster.productId),
                view = it.viewType,
            )
        }
    }

    private fun viewedBy(viewerIds: Collection<Long>) =
        Specification<EvidenceViewLog> { log, _, _ -> log.get<Long>("viewerId").`in`(viewerIds) }

    private fun viewedFrom(from: Instant) =
        Specification<EvidenceViewLog> { log, _, builder -> builder.greaterThanOrEqualTo(log.get("createdAt"), from) }

    private fun viewedBefore(before: Instant) =
        Specification<EvidenceViewLog> { log, _, builder -> builder.lessThan(log.get("createdAt"), before) }

    private fun ofCandidate(candidateId: Long) =
        Specification<EvidenceViewLog> { log, _, builder ->
            builder.equal(log.get<SuspectCluster>("cluster").get<Long>("id"), candidateId)
        }

    private fun ofView(view: EvidenceViewType) =
        Specification<EvidenceViewLog> { log, _, builder ->
            builder.equal(log.get<EvidenceViewType>("viewType"), view)
        }

    private fun LocalDate.startOfDay(): Instant = atStartOfDay(SEARCH_ZONE).toInstant()

    private companion object {
        val LATEST: Sort = Sort.by(Sort.Direction.DESC, "createdAt", "id")

        // 저장은 UTC지만 관리자는 한국 날짜로 찾는다.
        val SEARCH_ZONE: ZoneId = ZoneId.of("Asia/Seoul")
    }
}
