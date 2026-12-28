package com.vidi.global.error

import com.vidi.support.json
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import io.kotest.matchers.types.shouldBeInstanceOf
import jakarta.servlet.ServletException
import jakarta.validation.ConstraintViolationException
import jakarta.validation.Valid
import jakarta.validation.Validation
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.mock.web.MockHttpServletResponse
import org.springframework.mock.web.MockMultipartFile
import org.springframework.security.access.AccessDeniedException
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.validation.BeanPropertyBindingResult
import org.springframework.validation.BindException
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.ModelAttribute
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RequestPart
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.multipart.MaxUploadSizeExceededException
import org.springframework.web.multipart.MultipartFile
import org.springframework.web.server.ResponseStatusException

@WebMvcTest(controllers = [GlobalExceptionHandlerTest.ErrorTestController::class])
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandlerTest.ErrorTestController::class)
class GlobalExceptionHandlerTest
    @Autowired
    constructor(
        private val mockMvc: MockMvc,
    ) {
        @Test
        fun `BusinessException은 ErrorCode의 상태와 메시지로 응답한다`() {
            val response =
                mockMvc
                    .perform(get("/test/errors/business"))
                    .andReturn()
                    .response

            response.shouldBeError(404, ErrorCode.NOT_FOUND)
            response.json("$.errors") shouldBe emptyList<Any>()
            response.contentAsString shouldNotContain "video-42"
        }

        @Test
        fun `본문 검증 실패는 INVALID_INPUT과 필드 오류로 응답한다`() {
            val response =
                mockMvc
                    .perform(
                        post("/test/errors/body")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""{"videoUrl":"not-a-url"}"""),
                    ).andReturn()
                    .response

            response.shouldBeError(400, ErrorCode.INVALID_INPUT)
            response.json("$.errors.length()") shouldBe 1
            response.json("$.errors[0].field") shouldBe "videoUrl"
            response.json("$.errors[0].reason") shouldBe VIDEO_URL_REASON
        }

        @Test
        fun `파라미터 제약 위반은 INVALID_INPUT과 파라미터 오류로 응답한다`() {
            val response =
                mockMvc
                    .perform(get("/test/errors/param").param("size", "0"))
                    .andReturn()
                    .response

            response.shouldBeError(400, ErrorCode.INVALID_INPUT)
            response.json("$.errors[0].field") shouldBe "size"
            response.json("$.errors[0].reason") shouldBe SIZE_REASON
        }

        @Test
        fun `서비스·엔티티 검증 실패는 서버 오류로 보고 INTERNAL_ERROR로 응답한다`() {
            val response =
                mockMvc
                    .perform(get("/test/errors/constraint"))
                    .andReturn()
                    .response

            response.shouldBeError(500, ErrorCode.INTERNAL_ERROR)
            response.json("$.errors") shouldBe emptyList<Any>()
        }

        @Test
        fun `예상하지 못한 예외는 내부 정보 없이 INTERNAL_ERROR로 응답한다`() {
            val response =
                mockMvc
                    .perform(get("/test/errors/unexpected"))
                    .andReturn()
                    .response

            response.shouldBeError(500, ErrorCode.INTERNAL_ERROR)
            response.json("$.errors") shouldBe emptyList<Any>()
            response.contentAsString shouldNotContain "SELECT"
        }

        @Test
        fun `파라미터와 본문 검증이 함께 실패하면 본문 오류는 필드 이름으로 응답한다`() {
            val response =
                mockMvc
                    .perform(
                        post("/test/errors/mixed")
                            .param("size", "1")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""{"videoUrl":"not-a-url"}"""),
                    ).andReturn()
                    .response

            response.shouldBeError(400, ErrorCode.INVALID_INPUT)
            response.json("$.errors.length()") shouldBe 1
            response.json("$.errors[0].field") shouldBe "videoUrl"
            response.json("$.errors[0].reason") shouldBe VIDEO_URL_REASON
        }

        @Test
        fun `ModelAttribute 타입 불일치는 내부 메시지 없이 형식 오류로 응답한다`() {
            val response =
                mockMvc
                    .perform(get("/test/errors/model").param("size", "abc"))
                    .andReturn()
                    .response

            response.shouldBeError(400, ErrorCode.INVALID_INPUT)
            response.json("$.errors[0].field") shouldBe "size"
            response.json("$.errors[0].reason") shouldBe "형식이 올바르지 않습니다."
            response.contentAsString shouldNotContain "java.lang"
        }

        @Test
        fun `클래스 단위 검증 실패도 errors에 담는다`() {
            val response =
                mockMvc
                    .perform(get("/test/errors/global"))
                    .andReturn()
                    .response

            response.shouldBeError(400, ErrorCode.INVALID_INPUT)
            response.json("$.errors[0].field") shouldBe ""
            response.json("$.errors[0].reason") shouldBe PERIOD_REASON
        }

        @Test
        fun `반환값 검증 실패는 INTERNAL_ERROR로 응답한다`() {
            val response =
                mockMvc
                    .perform(get("/test/errors/return-value"))
                    .andReturn()
                    .response

            response.shouldBeError(500, ErrorCode.INTERNAL_ERROR)
            response.json("$.errors") shouldBe emptyList<Any>()
        }

        @Test
        fun `RequestParam 타입 불일치는 형식 오류로 응답한다`() {
            val response =
                mockMvc
                    .perform(get("/test/errors/param").param("size", "abc"))
                    .andReturn()
                    .response

            response.shouldBeError(400, ErrorCode.INVALID_INPUT)
            response.json("$.errors[0].field") shouldBe "size"
            response.json("$.errors[0].reason") shouldBe "형식이 올바르지 않습니다."
        }

        @Test
        fun `필수 파라미터 누락은 필수 값 오류로 응답한다`() {
            val response =
                mockMvc
                    .perform(get("/test/errors/param"))
                    .andReturn()
                    .response

            response.shouldBeError(400, ErrorCode.INVALID_INPUT)
            response.json("$.errors[0].field") shouldBe "size"
            response.json("$.errors[0].reason") shouldBe "필수 값입니다."
        }

        @Test
        fun `읽을 수 없는 본문은 INVALID_INPUT으로 응답한다`() {
            val response =
                mockMvc
                    .perform(
                        post("/test/errors/body")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{"),
                    ).andReturn()
                    .response

            response.shouldBeError(400, ErrorCode.INVALID_INPUT)
        }

        @Test
        fun `지원하지 않는 Content-Type은 UNSUPPORTED_MEDIA_TYPE과 지원하는 형식으로 응답한다`() {
            val response =
                mockMvc
                    .perform(
                        post("/test/errors/body")
                            .contentType(MediaType.TEXT_PLAIN)
                            .content("text"),
                    ).andReturn()
                    .response

            response.shouldBeError(415, ErrorCode.UNSUPPORTED_MEDIA_TYPE)
            response.getHeader(HttpHeaders.ACCEPT) shouldContain MediaType.APPLICATION_JSON_VALUE
        }

        @Test
        fun `없는 경로는 NOT_FOUND로 응답한다`() {
            val response =
                mockMvc
                    .perform(get("/test/errors/missing-path"))
                    .andReturn()
                    .response

            response.shouldBeError(404, ErrorCode.NOT_FOUND)
        }

        @Test
        fun `지원하지 않는 메서드는 METHOD_NOT_ALLOWED와 허용하는 메서드로 응답한다`() {
            val response =
                mockMvc
                    .perform(post("/test/errors/param"))
                    .andReturn()
                    .response

            response.shouldBeError(405, ErrorCode.METHOD_NOT_ALLOWED)
            response.getHeader(HttpHeaders.ALLOW) shouldBe "GET"
        }

        @Test
        fun `필수 헤더 누락은 500이 아닌 INVALID_INPUT으로 응답한다`() {
            val response =
                mockMvc
                    .perform(get("/test/errors/header"))
                    .andReturn()
                    .response

            response.shouldBeError(400, ErrorCode.INVALID_INPUT)
        }

        @Test
        fun `필수 multipart 파트 누락은 500이 아닌 INVALID_INPUT으로 응답한다`() {
            val response =
                mockMvc
                    .perform(multipart("/test/errors/part").file(MockMultipartFile("other", byteArrayOf(1))))
                    .andReturn()
                    .response

            response.shouldBeError(400, ErrorCode.INVALID_INPUT)
        }

        @Test
        fun `업로드 크기 초과는 PAYLOAD_TOO_LARGE로 응답한다`() {
            val response =
                mockMvc
                    .perform(get("/test/errors/upload-limit"))
                    .andReturn()
                    .response

            response.shouldBeError(413, ErrorCode.PAYLOAD_TOO_LARGE)
        }

        @Test
        fun `ResponseStatusException 404는 NOT_FOUND로 응답한다`() {
            val response =
                mockMvc
                    .perform(get("/test/errors/status").param("code", "404"))
                    .andReturn()
                    .response

            response.shouldBeError(404, ErrorCode.NOT_FOUND)
            response.contentAsString shouldNotContain "secret"
        }

        @Test
        fun `ResponseStatusException 409는 CONFLICT로 응답한다`() {
            val response =
                mockMvc
                    .perform(get("/test/errors/status").param("code", "409"))
                    .andReturn()
                    .response

            response.shouldBeError(409, ErrorCode.CONFLICT)
            response.contentAsString shouldNotContain "secret"
        }

        @Test
        fun `대응하는 ErrorCode가 없는 4xx는 INVALID_INPUT으로 응답한다`() {
            val response =
                mockMvc
                    .perform(get("/test/errors/status").param("code", "429"))
                    .andReturn()
                    .response

            response.shouldBeError(400, ErrorCode.INVALID_INPUT)
            response.contentAsString shouldNotContain "secret"
        }

        @Test
        fun `Spring 5xx 예외는 INTERNAL_ERROR로 응답한다`() {
            val response =
                mockMvc
                    .perform(get("/test/errors/status").param("code", "503"))
                    .andReturn()
                    .response

            response.shouldBeError(500, ErrorCode.INTERNAL_ERROR)
        }

        @Test
        fun `Security 예외는 처리하지 않고 Security 필터로 다시 던진다`() {
            val thrown =
                shouldThrow<ServletException> {
                    mockMvc.perform(get("/test/errors/access-denied"))
                }
            thrown.cause.shouldBeInstanceOf<AccessDeniedException>()
        }

        private fun MockHttpServletResponse.shouldBeError(
            expectedStatus: Int,
            errorCode: ErrorCode,
        ) {
            status shouldBe expectedStatus
            json("$").shouldBeInstanceOf<Map<String, Any?>>().keys shouldNotContain "success"
            json("$.code") shouldBe errorCode.name
            json("$.message") shouldBe errorCode.message
        }

        data class VideoRequest(
            @field:Pattern(regexp = "https://(www\\.)?youtube\\.com/.+", message = VIDEO_URL_REASON)
            val videoUrl: String,
        )

        data class PageCondition(
            val size: Int,
        )

        data class SearchCondition(
            @field:NotBlank(message = KEYWORD_REASON)
            val keyword: String,
        )

        @RestController
        @RequestMapping("/test/errors")
        class ErrorTestController {
            private val validator = Validation.buildDefaultValidatorFactory().validator

            @GetMapping("/business")
            fun business(): Unit = throw BusinessException(ErrorCode.NOT_FOUND, message = "video-42 not found")

            @PostMapping("/body")
            fun body(
                @RequestBody @Valid request: VideoRequest,
            ): VideoRequest = request

            @GetMapping("/param")
            fun param(
                @RequestParam @Min(1, message = SIZE_REASON) size: Int,
            ): Int = size

            @PostMapping("/mixed")
            fun mixed(
                @RequestParam @Min(1, message = SIZE_REASON) size: Int,
                @RequestBody @Valid request: VideoRequest,
            ): String = "$size ${request.videoUrl}"

            @GetMapping("/model")
            fun model(
                @ModelAttribute condition: PageCondition,
            ): PageCondition = condition

            @GetMapping("/global")
            fun global(): Unit =
                throw BindException(
                    BeanPropertyBindingResult(SearchCondition("a"), "period").apply {
                        reject("invalidPeriod", PERIOD_REASON)
                    },
                )

            @Valid
            @GetMapping("/return-value")
            fun returnValue(): VideoRequest = VideoRequest("not-a-url")

            @GetMapping("/header")
            fun header(
                @RequestHeader("X-Request-Id") requestId: String,
            ): String = requestId

            @PostMapping("/part")
            fun part(
                @RequestPart file: MultipartFile,
            ): String = file.name

            @GetMapping("/upload-limit")
            fun uploadLimit(): Unit = throw MaxUploadSizeExceededException(UPLOAD_LIMIT)

            @GetMapping("/status")
            fun status(
                @RequestParam code: Int,
            ): Unit = throw ResponseStatusException(HttpStatus.valueOf(code), "secret detail")

            @GetMapping("/constraint")
            fun constraint(): Unit = throw ConstraintViolationException(validator.validate(SearchCondition("")))

            @GetMapping("/unexpected")
            fun unexpected(): Unit = error("SELECT * FROM member failed")

            @GetMapping("/access-denied")
            fun accessDenied(): Unit = throw AccessDeniedException("denied")
        }

        companion object {
            const val VIDEO_URL_REASON = "유튜브 영상 URL 형식이 아닙니다."
            const val SIZE_REASON = "1 이상이어야 합니다."
            const val KEYWORD_REASON = "검색어를 입력해야 합니다."
            const val PERIOD_REASON = "시작일은 종료일보다 앞서야 합니다."
            const val UPLOAD_LIMIT = 10L
        }
    }
