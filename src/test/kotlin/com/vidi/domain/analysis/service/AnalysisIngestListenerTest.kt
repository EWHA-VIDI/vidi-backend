package com.vidi.domain.analysis.service

import com.vidi.domain.analysis.dto.AnalysisResult
import io.kotest.assertions.throwables.shouldThrow
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Test
import tools.jackson.module.kotlin.jacksonMapperBuilder

class AnalysisIngestListenerTest {
    private val queryService = mockk<AnalysisRunQueryService>()
    private val reader = mockk<AnalysisResultReader>()
    private val facade = mockk<AnalysisIngestFacade>()
    private val listener = AnalysisIngestListener(BUCKET, jacksonMapperBuilder().build(), queryService, reader, facade)

    @Test
    fun `manifest 생성 알림을 받으면 그 실행을 적재한다`() {
        val result = mockk<AnalysisResult>()
        every { queryService.isIngested(RUN_ID) } returns false
        every { reader.read(BUCKET, RUN_ID) } returns result
        every { facade.ingest(result) } returns 1

        listener.receive(message("runs/$RUN_ID/run-manifest.json"))

        verify(exactly = 1) { facade.ingest(result) }
    }

    @Test
    fun `이미 적재한 실행이면 읽지 않고 정상 종료한다`() {
        every { queryService.isIngested(RUN_ID) } returns true

        listener.receive(message("runs/$RUN_ID/run-manifest.json"))

        verify(exactly = 0) { reader.read(any(), any()) }
    }

    @Test
    fun `적재에 실패하면 예외를 그대로 던져 메시지를 남긴다`() {
        every { queryService.isIngested(RUN_ID) } returns false
        every { reader.read(BUCKET, RUN_ID) } throws IllegalArgumentException("체크섬")

        shouldThrow<IllegalArgumentException> { listener.receive(message("runs/$RUN_ID/run-manifest.json")) }
    }

    @Test
    fun `S3 알림 설정 확인 메시지는 적재 없이 정상 종료한다`() {
        listener.receive("""{"Service":"Amazon S3","Event":"s3:TestEvent","Bucket":"$BUCKET"}""")

        verify(exactly = 0) { queryService.isIngested(any()) }
    }

    @Test
    fun `수집 단계의 manifest나 다른 버킷의 알림은 적재하지 않는다`() {
        val collected = message("runs/$RUN_ID/raw/schema_v1/shard_01/manifest.json")
        val otherBucket = message("runs/$RUN_ID/run-manifest.json", bucket = "other")

        shouldThrow<IllegalArgumentException> { listener.receive(collected) }
        shouldThrow<IllegalArgumentException> { listener.receive(otherBucket) }

        verify(exactly = 0) { queryService.isIngested(any()) }
    }

    private fun message(
        key: String,
        bucket: String = BUCKET,
    ) = """{"Records":[{"eventName":"ObjectCreated:Put","s3":{"bucket":{"name":"$bucket"},"object":{"key":"$key"}}}]}"""

    companion object {
        private const val BUCKET = "test-bucket"
        private const val RUN_ID = "run_20261229T000000Z"
    }
}
