package com.vidi.domain.analysis.service

import com.vidi.domain.analysis.entity.SourceKind
import com.vidi.support.MutableClock
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Test
import software.amazon.awssdk.core.ResponseBytes
import software.amazon.awssdk.services.s3.S3Client
import software.amazon.awssdk.services.s3.model.GetObjectRequest
import software.amazon.awssdk.services.s3.model.GetObjectResponse
import tools.jackson.module.kotlin.jacksonMapperBuilder
import java.math.BigDecimal
import java.time.Instant
import java.util.function.Consumer

class AnalysisResultReaderTest {
    private val files = AnalysisResultFiles()

    @Test
    fun `파일이 manifest와 모두 맞으면 후보와 증거를 돌려준다`() {
        val result = read(files.objects)

        result.manifest.topicId shouldBe 1
        result.candidates.candidates.map { it.candidateKey } shouldContainExactly listOf("C001")
        result.rows.comments.size shouldBe 2
        result.evidences
            .getValue("C001")
            .signals.size shouldBe 3
        result.evidences
            .getValue("C001")
            .timeline.baselineEarlyShare shouldBe BigDecimal("0.25")
    }

    @Test
    fun `파일 내용이 체크섬과 다르면 내용을 드러내지 않고 거부한다`() {
        val key = "${files.prefix}/analysis/schema_v1/rows.json"
        val tampered =
            files.objects + (
                key to
                    files.objects
                        .getValue(key)
                        .decodeToString()
                        .replace("좋아졌어요", "나빠졌어요")
                        .toByteArray()
            )

        val exception = shouldThrow<IllegalArgumentException> { read(tampered) }

        exception.message shouldBe "manifest와 내용이 다른 파일: analysis/schema_v1/rows.json"
        exception.message.orEmpty() shouldNotContain "나빠졌어요"
    }

    @Test
    fun `manifest의 runId가 경로와 다르면 거부한다`() {
        val other = AnalysisResultFiles(runId = "run_20261230T000000Z")
        val swapped = files.objects + (files.manifestKey to other.objects.getValue(other.manifestKey))

        shouldThrow<IllegalArgumentException> { read(swapped) }.message.orEmpty() shouldContain "runId"
    }

    @Test
    fun `보관 기한이 지난 수집 데이터는 거부하고 합성 데이터는 읽는다`() {
        val afterExpiry = Instant.parse("2027-01-27T00:00:00Z")
        val synthetic = AnalysisResultFiles(sourceKind = "synthetic")

        val exception = shouldThrow<IllegalArgumentException> { read(files.objects, afterExpiry) }

        exception.message.orEmpty() shouldContain "보관 기한"
        read(synthetic.objects, afterExpiry).candidates.sourceKind shouldBe SourceKind.SYNTHETIC
    }

    @Test
    fun `후보 번호가 겹치면 증거가 섞이지 않게 거부한다`() {
        val duplicated = AnalysisResultFiles(defect = AnalysisResultFiles.Defect.DUPLICATE_KEY)

        shouldThrow<IllegalArgumentException> { read(duplicated.objects) }.message.orEmpty() shouldContain "후보 번호"
    }

    @Test
    fun `증거의 댓글이 후보와 다르면 거부한다`() {
        val mismatched = AnalysisResultFiles(defect = AnalysisResultFiles.Defect.OTHER_COMMENT)

        shouldThrow<IllegalArgumentException> { read(mismatched.objects) }.message.orEmpty() shouldContain "댓글이 다른"
    }

    @Test
    fun `증거의 제품이 후보와 다르면 거부한다`() {
        val mismatched = AnalysisResultFiles(defect = AnalysisResultFiles.Defect.OTHER_PRODUCT)

        shouldThrow<IllegalArgumentException> { read(mismatched.objects) }.message.orEmpty() shouldContain "다른 후보의"
    }

    @Test
    fun `신호 근거 문장이 하나가 아니면 거부한다`() {
        val mismatched = AnalysisResultFiles(defect = AnalysisResultFiles.Defect.MANY_SENTENCES)

        shouldThrow<IllegalArgumentException> { read(mismatched.objects) }.message.orEmpty() shouldContain "근거 문장"
    }

    @Test
    fun `공통 표현 위치가 원문을 벗어나면 거부한다`() {
        val outOfText = AnalysisResultFiles(defect = AnalysisResultFiles.Defect.EXPRESSION_OUT_OF_TEXT)

        shouldThrow<IllegalArgumentException> { read(outOfText.objects) }.message.orEmpty() shouldContain "공통 표현 위치"
    }

    @Test
    fun `후보 댓글이 이번 실행의 수집 행에 없으면 거부한다`() {
        val missing = AnalysisResultFiles(defect = AnalysisResultFiles.Defect.MISSING_ROW)

        shouldThrow<IllegalArgumentException> { read(missing.objects) }.message.orEmpty() shouldContain "rows.json에 없는"
    }

    private fun read(
        objects: Map<String, ByteArray>,
        now: Instant = Instant.parse("2026-12-29T02:00:00Z"),
    ) = readerOf(objects, now).read("test-bucket", files.runId)

    private fun readerOf(
        objects: Map<String, ByteArray>,
        now: Instant,
    ): AnalysisResultReader {
        val s3Client =
            mockk<S3Client> {
                every { getObjectAsBytes(any<Consumer<GetObjectRequest.Builder>>()) } answers {
                    val request = GetObjectRequest.builder()
                    firstArg<Consumer<GetObjectRequest.Builder>>().accept(request)
                    val body = objects.getValue(request.build().key())
                    ResponseBytes.fromByteArray(GetObjectResponse.builder().build(), body)
                }
            }
        val clock = MutableClock(now)
        return AnalysisResultReader(s3Client, jacksonMapperBuilder().build(), clock)
    }
}
