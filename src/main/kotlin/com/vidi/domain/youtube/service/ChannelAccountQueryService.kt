package com.vidi.domain.youtube.service

import com.vidi.domain.youtube.repository.ChannelAccountRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant

@Service
@Transactional(readOnly = true)
class ChannelAccountQueryService(
    private val channelAccountRepository: ChannelAccountRepository,
) {
    /** 채널 ID별 채널 생성 시각. 수집하지 못한 채널은 넣지 않는다. */
    fun getPublishedAt(channelIds: Collection<String>): Map<String, Instant> =
        channelAccountRepository
            .findAllById(channelIds)
            .mapNotNull { account -> account.channelPublishedAt?.let { account.channelId to it } }
            .toMap()
}
