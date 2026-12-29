package com.vidi.domain.youtube.service

import com.vidi.domain.product.entity.Category
import com.vidi.domain.product.entity.Topic
import com.vidi.domain.youtube.dto.CollectedChannel
import com.vidi.domain.youtube.dto.CollectedComment
import com.vidi.domain.youtube.dto.CollectedRows
import com.vidi.domain.youtube.dto.CollectedVideo
import io.kotest.matchers.shouldBe
import jakarta.persistence.EntityManager
import org.hibernate.SessionFactory
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.transaction.annotation.Transactional
import java.time.Instant

@SpringBootTest
@Transactional
class YoutubeCommandServiceTest
    @Autowired
    constructor(
        private val youtubeCommandService: YoutubeCommandService,
        private val entityManager: EntityManager,
    ) {
        @Test
        fun `새 행을 저장할 때 행마다 조회하지 않는다`() {
            val topic = saveTopic()
            val statistics = entityManager.entityManagerFactory.unwrap(SessionFactory::class.java).statistics
            val rows = rows(count = 50)
            statistics.isStatisticsEnabled = true
            statistics.clear()

            youtubeCommandService.saveCollected(topic.id, rows)
            entityManager.flush()
            val statements = statistics.prepareStatementCount
            statistics.isStatisticsEnabled = false

            // 채널, 영상, 댓글을 한 번씩 조회하고 행마다 INSERT만 한다.
            statements shouldBe TABLES + rows.channels.size + rows.videos.size + rows.comments.size
        }

        private fun saveTopic(): Topic {
            val category = Category(name = "스킨케어").also(entityManager::persist)
            val topic = Topic(category = category, name = "여드름", seedKeywords = "여드름").also(entityManager::persist)
            entityManager.flush()
            return topic
        }

        private fun rows(count: Int) =
            CollectedRows(
                schemaVersion = "v1",
                runId = "run_20261229T000000Z",
                videos = List(count) { CollectedVideo("test-video$it", id("ch_", it), "앰플 후기", AT, null, AT) },
                channels = List(count) { CollectedChannel(id("ch_", it), null, null, AT) },
                comments =
                    List(count) {
                        CollectedComment(id("cm_", it), "test-video$it", id("ch_", it), null, "좋아요", null, AT, AT)
                    },
            )

        private fun id(
            prefix: String,
            index: Int,
        ) = prefix + index.toString().padStart(64, '0')

        companion object {
            private const val TABLES = 3L
            private val AT = Instant.parse("2026-12-28T00:00:00Z")
        }
    }
