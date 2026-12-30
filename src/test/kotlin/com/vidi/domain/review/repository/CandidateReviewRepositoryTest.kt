package com.vidi.domain.review.repository

import com.vidi.domain.analysis.entity.AnalysisRun
import com.vidi.domain.analysis.entity.SuspectCluster
import com.vidi.domain.product.entity.Category
import com.vidi.domain.product.entity.Product
import com.vidi.domain.product.entity.Topic
import com.vidi.domain.review.entity.CandidateReview
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.string.shouldContain
import jakarta.persistence.EntityManager
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant

@SpringBootTest
@Transactional
class CandidateReviewRepositoryTest
    @Autowired
    constructor(
        private val candidateReviewRepository: CandidateReviewRepository,
        private val entityManager: EntityManager,
    ) {
        @Test
        fun `같은 후보의 검토를 하나 더 저장하면 유니크 제약으로 거부된다`() {
            val clusterId = saveCluster().id
            candidateReviewRepository.saveAndFlush(CandidateReview(clusterId = clusterId))

            val exception =
                shouldThrow<DataIntegrityViolationException> {
                    candidateReviewRepository.saveAndFlush(CandidateReview(clusterId = clusterId))
                }
            exception.mostSpecificCause.message shouldContain "uk_candidate_review_cluster_id"
        }

        private fun saveCluster(): SuspectCluster {
            val category = persist(Category(name = "스킨케어"))
            val topic = persist(Topic(category = category, name = "여드름", seedKeywords = "여드름,트러블"))
            val product = persist(Product(category = category, name = "테스트 앰플"))
            val run = persist(AnalysisRun(topicId = topic.id, startedAt = STARTED))
            return persist(SuspectCluster(run, product.id, BigDecimal("0.9200"), 3, 5, 2))
        }

        private fun <T : Any> persist(entity: T): T = entity.also(entityManager::persist)

        companion object {
            private val STARTED = Instant.parse("2026-12-20T00:00:00Z")
        }
    }
