package com.vidi.domain.analysis.service

import com.vidi.domain.analysis.entity.AnalysisRunStatus
import com.vidi.domain.analysis.entity.SuspectCluster
import com.vidi.domain.analysis.repository.SuspectClusterRepository
import com.vidi.global.error.BusinessException
import com.vidi.global.error.ErrorCode
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
@Transactional(readOnly = true)
class ClusterQueryService(
    private val suspectClusterRepository: SuspectClusterRepository,
) {
    fun getCluster(clusterId: Long): SuspectCluster =
        suspectClusterRepository.findByIdOrNull(clusterId)
            ?: throw BusinessException(ErrorCode.NOT_FOUND, message = "cluster $clusterId not found")

    /** 적재가 끝난 실행의 군집. 공개 전이면 없는 군집과 똑같이 NOT_FOUND로 처리한다. */
    fun getPublishedCluster(clusterId: Long): SuspectCluster =
        suspectClusterRepository.findByIdAndAnalysisRunStatus(clusterId, AnalysisRunStatus.DONE)
            ?: throw BusinessException(ErrorCode.NOT_FOUND, message = "published cluster $clusterId not found")

    /** 군집 ID별 군집. */
    fun getClusters(clusterIds: Collection<Long>): Map<Long, SuspectCluster> =
        suspectClusterRepository.findAllById(clusterIds).associateBy { it.id }

    /** 같은 제품의 다른 군집 ID. */
    fun getSameProductClusterIds(cluster: SuspectCluster): List<Long> =
        suspectClusterRepository
            .findAllByProductId(cluster.productId)
            .map { it.id }
            .filter { it != cluster.id }
}
