package com.vidi.domain.product.service

import com.vidi.domain.product.repository.TopicRepository
import com.vidi.global.error.BusinessException
import com.vidi.global.error.ErrorCode
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
@Transactional(readOnly = true)
class TopicQueryService(
    private val topicRepository: TopicRepository,
) {
    fun getCategoryId(topicId: Long): Long =
        topicRepository.findByIdOrNull(topicId)?.category?.id
            ?: throw BusinessException(ErrorCode.NOT_FOUND, message = "topic $topicId not found")
}
