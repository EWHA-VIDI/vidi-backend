package com.vidi.domain.analysis.service

import com.vidi.domain.analysis.dto.AnalysisResult
import com.vidi.domain.analysis.dto.CandidateFile
import com.vidi.domain.analysis.dto.EvidenceFile
import com.vidi.domain.analysis.dto.RunManifest
import com.vidi.domain.analysis.entity.AnalysisRun
import com.vidi.domain.analysis.entity.AnalysisRunStatus
import com.vidi.domain.analysis.entity.ClusterAccount
import com.vidi.domain.analysis.entity.ClusterLawExpression
import com.vidi.domain.analysis.entity.ClusterLawMatch
import com.vidi.domain.analysis.entity.ClusterMember
import com.vidi.domain.analysis.entity.ClusterMemberExpression
import com.vidi.domain.analysis.entity.ClusterSignal
import com.vidi.domain.analysis.entity.ClusterTimeBucket
import com.vidi.domain.analysis.entity.ClusterVideo
import com.vidi.domain.analysis.entity.SignalType
import com.vidi.domain.analysis.entity.SuspectCluster
import com.vidi.domain.product.entity.Category
import com.vidi.domain.product.entity.Product
import com.vidi.domain.product.entity.Topic
import com.vidi.domain.review.entity.CandidateReview
import com.vidi.domain.review.entity.CandidateReviewStatus
import com.vidi.domain.youtube.dto.CollectedRows
import com.vidi.domain.youtube.entity.Comment
import com.vidi.global.error.BusinessException
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe
import jakarta.persistence.EntityManager
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.transaction.annotation.Transactional
import tools.jackson.databind.json.JsonMapper
import tools.jackson.module.kotlin.readValue
import java.math.BigDecimal
import java.time.Instant

@SpringBootTest
@Transactional
class AnalysisIngestFacadeTest
    @Autowired
    constructor(
        private val analysisIngestFacade: AnalysisIngestFacade,
        private val analysisRunQueryService: AnalysisRunQueryService,
        private val jsonMapper: JsonMapper,
        private val entityManager: EntityManager,
    ) {
        @Test
        fun `분석 결과를 적재하면 후보와 신호, 유사도, 검토 대기가 저장된다`() {
            val topic = saveTopic()

            ingest(AnalysisResultFiles(topicId = topic.id)) shouldBe 1

            val run = findAll<AnalysisRun>().single { it.sourceRunId == RUN_ID }
            run.status shouldBe AnalysisRunStatus.DONE
            run.topicId shouldBe topic.id
            run.startedAt shouldBe Instant.parse("2026-12-29T00:00:00Z")
            run.expiresAt shouldBe Instant.parse("2027-01-27T00:00:00Z")
            analysisRunQueryService.isIngested(RUN_ID) shouldBe true

            val cluster = clusterOf(run)
            cluster.suspicionScore shouldBe BigDecimal("0.8123")
            entityManager.find(Product::class.java, cluster.productId).dictionaryId shouldBe "P9001"
            cluster.baselineEarlyShare shouldBe BigDecimal("0.25")
            val members = findAll<ClusterMember>().filter { it.cluster.id == cluster.id }
            members.map { it.commentId to it.similarity } shouldContainExactlyInAnyOrder
                listOf(AnalysisResultFiles.COMMENT_A to BigDecimal("0.86"), AnalysisResultFiles.COMMENT_B to null)
            count("ClusterSignal", cluster) shouldBe 3
            val review = findAll<CandidateReview>().single { it.clusterId == cluster.id }
            review.status shouldBe CandidateReviewStatus.PENDING
        }

        @Test
        fun `파이프라인이 계산한 증거를 다시 계산하지 않게 나눠 저장한다`() {
            ingest(AnalysisResultFiles(topicId = saveTopic().id))

            val cluster = clusterOf(findAll<AnalysisRun>().single { it.sourceRunId == RUN_ID })
            cluster.earlyShare shouldBe BigDecimal("1.00")
            val signal = findAll<ClusterSignal>().single { it.signalType == SignalType.TIME_SYNC }
            (signal.isMet to signal.evidence) shouldBe (false to "24시간 안")
            val member = findAll<ClusterMember>().single { it.commentId == AnalysisResultFiles.COMMENT_B }
            listOf(member.accountLabel, member.videoLabel, member.minutesAfterUpload) shouldBe listOf("계정 B", "V1", 120)
            findAll<ClusterMemberExpression>().map {
                Triple(it.clusterMember.commentId, it.startIndex, it.endIndex)
            } shouldContainExactlyInAnyOrder
                listOf(Triple(AnalysisResultFiles.COMMENT_A, 0, 4), Triple(AnalysisResultFiles.COMMENT_A, 5, 7))
            findAll<ClusterVideo>().map { Triple(it.videoId, it.label, it.accountCount) } shouldBe
                listOf(Triple(AnalysisResultFiles.VIDEO, "V1", 2))
            findAll<ClusterAccount>().map { it.label to it.accountAgeDays } shouldContainExactlyInAnyOrder
                listOf("계정 A" to 2526, "계정 B" to null)
            findAll<ClusterTimeBucket>().map { it.fromHour to it.commentCount } shouldContainExactlyInAnyOrder
                listOf(1 to 1, 2 to 1)
            findAll<ClusterLawMatch>().map { it.expressionType to it.commentCount } shouldBe
                listOf("의약품 오인 표현" to 2)
            findAll<ClusterLawExpression>().map { it.commentId to it.content } shouldBe
                listOf(AnalysisResultFiles.COMMENT_A to "좋아졌어요")
        }

        @Test
        fun `같은 댓글을 다시 적재하면 늦게 수집한 값으로 바꾸고 이전 분석의 원문은 남긴다`() {
            val topic = saveTopic()
            ingest(AnalysisResultFiles(topicId = topic.id))

            ingest(
                AnalysisResultFiles(
                    runId = "run_20261230T000000Z",
                    topicId = topic.id,
                    collectedAt = "2026-12-30T00:00:00Z",
                    commentText = "수정한 댓글",
                ),
            )

            findAll<Comment>().map { it.commentId to it.content } shouldContainExactlyInAnyOrder
                listOf(AnalysisResultFiles.COMMENT_A to "수정한 댓글", AnalysisResultFiles.COMMENT_B to "수정한 댓글")
            findAll<ClusterMember>().map { it.content }.toSet() shouldBe setOf("이 앰플 쓰고 좋아졌어요", "수정한 댓글")
            findAll<Product>().count { it.dictionaryId == "P9001" } shouldBe 1
        }

        @Test
        fun `먼저 수집한 값이 늦게 들어오면 기존 값을 유지한다`() {
            val topic = saveTopic()
            ingest(AnalysisResultFiles(topicId = topic.id, commentText = "최신 댓글"))

            ingest(
                AnalysisResultFiles(
                    runId = "run_20261220T000000Z",
                    topicId = topic.id,
                    collectedAt = "2026-12-20T00:00:00Z",
                    commentText = "예전 댓글",
                ),
            )

            findAll<Comment>().map { it.content }.toSet() shouldBe setOf("최신 댓글")
        }

        @Test
        fun `같은 실행을 한 번 더 적재하면 유니크 제약으로 거부된다`() {
            val topic = saveTopic()
            ingest(AnalysisResultFiles(topicId = topic.id))

            shouldThrow<DataIntegrityViolationException> { ingest(AnalysisResultFiles(topicId = topic.id)) }
        }

        @Test
        fun `없는 주제면 적재하지 않는다`() {
            shouldThrow<BusinessException> { ingest(AnalysisResultFiles(topicId = Long.MAX_VALUE)) }
        }

        private fun ingest(files: AnalysisResultFiles): Int =
            analysisIngestFacade.ingest(resultOf(files)).also {
                entityManager.flush()
                entityManager.clear()
            }

        private fun resultOf(files: AnalysisResultFiles): AnalysisResult {
            val directory = "${files.prefix}/analysis/schema_v1"

            fun content(name: String) = files.objects.getValue("$directory/$name").decodeToString()
            val evidence = jsonMapper.readValue<EvidenceFile>(content("evidence/C001.json"))
            return AnalysisResult(
                manifest = jsonMapper.readValue<RunManifest>(files.objects.getValue(files.manifestKey)),
                candidates = jsonMapper.readValue<CandidateFile>(content("candidates.json")),
                rows = jsonMapper.readValue<CollectedRows>(content("rows.json")),
                evidences = mapOf("C001" to evidence),
            )
        }

        private fun saveTopic(): Topic {
            val category = Category(name = "스킨케어").also(entityManager::persist)
            return Topic(category = category, name = "여드름", seedKeywords = "여드름").also(entityManager::persist)
        }

        private fun clusterOf(run: AnalysisRun) = findAll<SuspectCluster>().single { it.analysisRun.id == run.id }

        private fun count(
            entity: String,
            cluster: SuspectCluster,
        ): Long =
            entityManager
                .createQuery("select count(e) from $entity e where e.cluster.id = :id", Long::class.javaObjectType)
                .setParameter("id", cluster.id)
                .singleResult

        private inline fun <reified T : Any> findAll(): List<T> =
            entityManager.createQuery("select e from ${T::class.simpleName} e", T::class.java).resultList

        companion object {
            private const val RUN_ID = "run_20261229T000000Z"
        }
    }
