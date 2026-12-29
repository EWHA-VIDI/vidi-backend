package com.vidi.domain.analysis.service

import io.awspring.cloud.sqs.annotation.SqsListener
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.stereotype.Component
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper
import java.net.URLDecoder

/**
 * S3의 run-manifest.json 생성 알림을 SQS로 받아 분석 결과를 적재한다.
 *
 * 정상 종료하면 메시지가 삭제된다. 예외를 던지면 메시지가 남아 다시 처리되고, 계속 실패하면 DLQ로 간다.
 * 예외 로그는 Spring Cloud AWS가 남긴다.
 */
@Component
@ConditionalOnProperty(prefix = "vidi.ingest", name = ["enabled"], havingValue = "true")
class AnalysisIngestListener(
    @Value("\${vidi.ingest.data-bucket}") private val dataBucket: String,
    private val jsonMapper: JsonMapper,
    private val analysisRunQueryService: AnalysisRunQueryService,
    private val analysisResultReader: AnalysisResultReader,
    private val analysisIngestFacade: AnalysisIngestFacade,
) {
    // 적재 한 번이 DB를 오래 쓰므로 하나씩 처리한다.
    @SqsListener("\${vidi.ingest.queue-url}", maxConcurrentMessages = "1", maxMessagesPerPoll = "1")
    fun receive(body: String) {
        val event = jsonMapper.readTree(body)
        if (event.path("Event").asString("") == TEST_EVENT) {
            log.info("S3 알림 설정 확인 메시지를 받았습니다.")
            return
        }
        val records = event.path("Records")
        require(records.isArray && !records.isEmpty) { "S3 알림 형식이 아닌 메시지" }
        records.forEach { ingest(runIdOf(it)) }
    }

    private fun ingest(runId: String) {
        if (analysisRunQueryService.isIngested(runId)) {
            log.info("이미 적재한 분석 결과입니다. runId={}", runId)
            return
        }
        val count = analysisIngestFacade.ingest(analysisResultReader.read(dataBucket, runId))
        log.info("분석 결과를 적재했습니다. runId={}, candidates={}", runId, count)
    }

    private fun runIdOf(record: JsonNode): String {
        val s3 = record.path("s3")
        require(s3.path("bucket").path("name").asString("") == dataBucket) { "다른 버킷의 알림" }
        val key = URLDecoder.decode(s3.path("object").path("key").asString(""), Charsets.UTF_8)
        val match = requireNotNull(MANIFEST_KEY.matchEntire(key)) { "run-manifest.json이 아닌 알림: $key" }
        return match.groupValues[1]
    }

    companion object {
        private val log = LoggerFactory.getLogger(AnalysisIngestListener::class.java)
        private const val TEST_EVENT = "s3:TestEvent"
        private val MANIFEST_KEY = Regex("runs/(run_\\d{8}T\\d{6}Z)/run-manifest\\.json")
    }
}
