package com.vidi.domain.analysis.service

import java.security.MessageDigest
import java.util.HexFormat

/**
 * 테스트용 분석 결과 파일. 후보 하나(C001)에 댓글 두 개가 있고, 키는 S3 객체 키다.
 */
class AnalysisResultFiles(
    val runId: String = "run_20261229T000000Z",
    private val topicId: Long = 1,
    private val collectedAt: String = "2026-12-28T00:00:00Z",
    private val commentText: String = "이 앰플 쓰고 좋아졌어요",
    private val sourceKind: String = "youtube",
    private val defect: Defect? = null,
) {
    val prefix = "runs/$runId"
    val manifestKey = "$prefix/run-manifest.json"

    private val results =
        mapOf(
            "analysis/schema_v1/candidates.json" to candidates(),
            "analysis/schema_v1/rows.json" to rows(),
            "analysis/schema_v1/evidence/C001.json" to evidence(),
        )

    val objects: Map<String, ByteArray> =
        results.map { (path, body) -> "$prefix/$path" to body.toByteArray() }.toMap() +
            (manifestKey to manifest().toByteArray())

    private fun manifest(): String {
        val files =
            results.entries.joinToString(",") { (path, body) ->
                val bytes = body.toByteArray()
                val sha256 = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes))
                """{"path":"$path","size":${bytes.size},"sha256":"$sha256"}"""
            }
        return """
            {"schemaVersion":"v1","kind":"analysis","runId":"$runId","topicId":$topicId,
             "generatedAt":"2026-12-29T01:00:00Z","expiresAt":"2027-01-27T00:00:00Z","files":[$files]}
            """.trimIndent()
    }

    private fun candidates() =
        """
        {"schemaVersion":"v1","runId":"$runId","sourceKind":"$sourceKind","generatedAt":"2026-12-29T01:00:00Z",
         "expiresAt":"2027-01-27T00:00:00Z","targetVideoCount":20,"targetCommentCount":300,
         "candidates":[${List(if (defect == Defect.DUPLICATE_KEY) 2 else 1) { candidate() }.joinToString(",")}]}
        """.trimIndent()

    private fun candidate() =
        """
        {"candidateKey":"C001","rank":1,"productId":"P9001","productName":"테스트 앰플",
           "suspicionScore":0.8123,"accountCount":2,"commentCount":2,"videoCount":1,
           "commentIds":["$COMMENT_A","$COMMENT_B"],"evidenceFile":"evidence/C001.json"}
        """.trimIndent()

    private fun rows() =
        """
        {"schemaVersion":"v1","runId":"$runId",
         "videos":[{"videoId":"$VIDEO","uploaderChannelId":"$CHANNEL_A","title":"앰플 후기",
           "publishedAt":"2026-12-01T00:00:00Z","commentCount":null,"collectedAt":"$collectedAt"}],
         "channels":[
           {"channelId":"$CHANNEL_A","publishedAt":${if (defect == Defect.UNKNOWN_VALUES) null else "\"2020-01-01T00:00:00Z\""},"subscriberCount":10,"collectedAt":"$collectedAt"},
           {"channelId":"$CHANNEL_B","publishedAt":null,"subscriberCount":null,"collectedAt":"$collectedAt"}],
         "comments":[
           {"commentId":"$COMMENT_A","videoId":"$VIDEO","authorChannelId":"$CHANNEL_A","parentCommentId":null,
            "text":"$commentText","likeCount":${if (defect == Defect.UNKNOWN_VALUES) null else 3},"publishedAt":"2026-12-01T01:00:00Z","collectedAt":"$collectedAt"},
           {"commentId":"${if (defect == Defect.MISSING_ROW) CHANNEL_B else COMMENT_B}","videoId":"$VIDEO","authorChannelId":"$CHANNEL_B","parentCommentId":null,
            "text":"$commentText","likeCount":null,"publishedAt":"2026-12-01T02:00:00Z","collectedAt":"$collectedAt"}]}
        """.trimIndent()

    private fun evidence() =
        """
        {"schemaVersion":"v1","runId":"$runId","candidateKey":"C001",
         "productId":"${if (defect == Defect.OTHER_PRODUCT) "P9002" else "P9001"}","productName":"테스트 앰플",
         "signals":{
           "account":{"signalType":"CROSS_VIDEO","value":0.5,"contribution":0.2,"met":true,"evidences":[${if (defect == Defect.MANY_SENTENCES) "\"계정 2개\",\"영상 1개\"" else "\"계정 2개\""}]},
           "sentence":{"signalType":"TEXT_SIMILARITY","value":0.9,"contribution":0.4123,"met":true,"evidences":["유사도 0.9"]},
           "time":{"signalType":"TIME_SYNC","value":0.6,"contribution":0.2,"met":false,"evidences":["24시간 안"]}},
         "graph":{"videos":[{"label":"V1","videoId":"$VIDEO","title":"앰플 후기","accountCount":2}],
           "edges":[{"accountLabel":"계정 A","videoLabel":"V1","commentCount":1}]},
         "comments":[
           {"commentId":"$COMMENT_A","accountLabel":"계정 A","videoLabel":"V1","minutesAfterUpload":60,"similarity":0.86,
            "text":"$commentText","commonExpressions":[{"start":0,"end":4},{"start":5,"end":${if (defect == Defect.EXPRESSION_OUT_OF_TEXT) 100 else 7}}]},
           {"commentId":"${if (defect == Defect.OTHER_COMMENT) CHANNEL_B else COMMENT_B}","accountLabel":"계정 B",
            "videoLabel":"V1","minutesAfterUpload":120,"similarity":null,"text":"$commentText","commonExpressions":[]}],
         "timeline":{"bucketHours":1,"buckets":[{"fromHour":1,"commentCount":1},{"fromHour":2,"commentCount":1}],
           "earlyWindowHours":6,"earlyShare":1.0,"baselineEarlyShare":0.25},
         "accounts":[
           {"accountLabel":"계정 A","accountAgeDays":2526,"commentCount":1,"videoCount":1},
           {"accountLabel":"계정 B","accountAgeDays":null,"commentCount":1,"videoCount":1}]}
        """.trimIndent()

    /** 체크섬은 맞지만 내용이 서로 어긋나거나 일부 값을 모르는 결과. */
    enum class Defect {
        DUPLICATE_KEY,
        OTHER_COMMENT,
        OTHER_PRODUCT,
        MANY_SENTENCES,
        EXPRESSION_OUT_OF_TEXT,
        MISSING_ROW,
        UNKNOWN_VALUES,
    }

    companion object {
        const val VIDEO = "test-video1"
        val CHANNEL_A = "ch_" + "a".repeat(64)
        val CHANNEL_B = "ch_" + "b".repeat(64)
        val COMMENT_A = "cm_" + "a".repeat(64)
        val COMMENT_B = "cm_" + "b".repeat(64)
    }
}
