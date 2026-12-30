package com.vidi.domain.youtube.repository

import com.vidi.domain.product.entity.Category
import com.vidi.domain.product.entity.Topic
import com.vidi.domain.product.repository.CategoryRepository
import com.vidi.domain.product.repository.TopicRepository
import com.vidi.domain.youtube.entity.Comment
import com.vidi.domain.youtube.entity.Video
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import jakarta.persistence.EntityManager
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.data.repository.findByIdOrNull
import org.springframework.transaction.annotation.Transactional
import java.time.Instant

@SpringBootTest
@Transactional
class CommentRepositoryTest
    @Autowired
    constructor(
        private val categoryRepository: CategoryRepository,
        private val topicRepository: TopicRepository,
        private val videoRepository: VideoRepository,
        private val commentRepository: CommentRepository,
        private val entityManager: EntityManager,
    ) {
        @Test
        fun `가명 ID 길이의 댓글을 영상과 함께 저장하고 다시 읽는다`() {
            val video = saveVideo()
            commentRepository.saveAndFlush(
                Comment(
                    commentId = COMMENT_ID,
                    video = video,
                    authorChannelId = CHANNEL_ID,
                    content = "피부 고민이 많았는데 이 제품 쓰고 좋아졌어요",
                    publishedAt = PUBLISHED,
                    collectedAt = PUBLISHED,
                ),
            )
            entityManager.clear()

            val found = commentRepository.findByIdOrNull(COMMENT_ID).shouldNotBeNull()
            found.video.videoId shouldBe "dQw4w9WgXcQ"
            found.authorChannelId shouldBe CHANNEL_ID
            found.parentCommentId shouldBe null
            found.likeCount shouldBe 0
            found.publishedAt shouldBe PUBLISHED
        }

        @Test
        fun `작성자 정보가 없는 댓글은 작성자 채널 ID를 null로 저장한다`() {
            commentRepository.saveAndFlush(
                Comment(
                    commentId = COMMENT_ID,
                    video = saveVideo(),
                    authorChannelId = null,
                    content = "작성자 정보가 없는 댓글",
                    publishedAt = PUBLISHED,
                    collectedAt = PUBLISHED,
                ),
            )
            entityManager.clear()

            val found = commentRepository.findByIdOrNull(COMMENT_ID).shouldNotBeNull()
            found.authorChannelId shouldBe null
        }

        private fun saveVideo(): Video {
            val category = categoryRepository.save(Category(name = "스킨케어"))
            val topic = topicRepository.save(Topic(category = category, name = "여드름", seedKeywords = "여드름,트러블"))
            return videoRepository.save(
                Video(
                    videoId = "dQw4w9WgXcQ",
                    topicId = topic.id,
                    uploaderChannelId = CHANNEL_ID,
                    title = "[합성] 스킨케어 리뷰",
                    publishedAt = PUBLISHED,
                    collectedAt = PUBLISHED,
                ),
            )
        }

        companion object {
            private val CHANNEL_ID = "ch_" + "a".repeat(64)
            private val COMMENT_ID = "cm_" + "b".repeat(64)
            private val PUBLISHED = Instant.parse("2026-12-01T09:00:00Z")
        }
    }
