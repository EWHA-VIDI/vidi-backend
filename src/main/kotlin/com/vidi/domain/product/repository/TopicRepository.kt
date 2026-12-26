package com.vidi.domain.product.repository

import com.vidi.domain.product.entity.Topic
import org.springframework.data.jpa.repository.JpaRepository

interface TopicRepository : JpaRepository<Topic, Long>
