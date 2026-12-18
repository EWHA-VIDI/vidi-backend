package com.vidi.domain.youtube.repository

import com.vidi.domain.youtube.entity.ChannelAccount
import org.springframework.data.jpa.repository.JpaRepository

interface ChannelAccountRepository : JpaRepository<ChannelAccount, String>
