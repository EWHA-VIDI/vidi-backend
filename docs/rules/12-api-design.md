# API 설계

담당자: 김서현

## 규칙

### URL

- 업무 API는 `/api`로 시작하고 인증 없이 여는 인증 API는 `/api/auth/**` 아래에 둔다.
- 리소스는 영문 소문자 복수형 명사로 쓰고 여러 단어는 kebab-case로 잇는다.
- 하위 리소스는 `/api/videos/{videoId}/comments`처럼 상위 리소스 식별자 아래에 둔다.
- 동작은 HTTP 메서드로 나타낸다. GET은 조회, POST는 생성, PATCH는 일부 수정, PUT은 전체 교체, DELETE는 삭제에 쓴다.
- 경로 변수는 리소스 식별자에만 쓰고 이름은 `{videoId}`처럼 camelCase로 쓴다.
- 검색, 필터, 정렬 조건은 camelCase 쿼리 파라미터로 받는다.
- 목록 API는 `page`(0부터)와 `size` 쿼리 파라미터로 받고 `PageResponse`로 응답한다.
- 요청과 응답 JSON 필드는 camelCase로 쓴다.
- 응답 형식과 상태 코드는 [API 계약](10-api-contract.md)을 따른다.

### Swagger

- Swagger 어노테이션은 Controller와 요청·응답 DTO에만 붙인다.
- Controller 클래스에 `@Tag(name = "도메인")`을 붙인다.
- 모든 엔드포인트에 `@Operation(summary = "한 줄 설명")`을 붙인다.
- 그 API에서만 생기는 ErrorCode는 `@Operation`의 `description`에 적는다.
- DTO 필드의 이름과 타입만으로 뜻이나 형식을 알기 어려울 때만 `@Schema`에 설명이나 예시를 적는다.
- 요청 DTO는 검증 어노테이션으로 필수 여부를 추론할 수 있으면 필드마다 `requiredMode`를 지정하지 않는다.
- 응답 DTO는 Kotlin의 null을 허용하지 않는 타입만으로 필수 필드가 문서에 표시되지 않을 수 있다. 이때는 필드마다 `requiredMode`를 반복하지 않고 클래스에 `@Schema(requiredProperties = ["accessToken", "role", "status"])`처럼 항상 응답에 포함되는 필드를 한 번에 지정한다.
- 문자열 타입만으로 허용값을 알 수 없는 경우 `@field:Schema(allowableValues = ["ADMIN", "INVESTIGATOR"])`로 보완한다. enum으로 전환해 허용값이 자동으로 표시되면 중복 선언을 제거한다.
- 로컬 `/v3/api-docs`의 `components.schemas`에서 요청·응답 DTO의 `required` 목록과 각 필드의 `enum` 값이 실제 API 계약과 일치하는지 확인한다.

### Validation

- 요청 본문은 `@RequestBody @Valid`로 받고 DTO 필드에 `@field:` 대상으로 제약을 붙인다.
- 쿼리·경로 파라미터 제약은 Controller 메서드 파라미터에 직접 붙인다.
- 모든 제약 어노테이션의 `message`에 한국어 사유를 적는다. 이 값이 `errors[].reason`으로 나간다.
- 필드 단위 사유가 필요한 필수 값은 nullable 타입에 `@field:NotNull` 또는 `@field:NotBlank`를 붙인다.
- 필수, 길이, 형식, 범위처럼 요청만 보고 알 수 있는 검증은 DTO에서 한다.
- 사용자 입력 검증은 Controller에서 끝낸다. Service나 Entity에서 난 ConstraintViolationException은 사용자 입력 오류가 아니라 서버 오류로 보고 500 `INTERNAL_ERROR`로 응답한다.
- 여러 필드를 함께 보는 클래스 단위 검증 실패는 `errors[].field`가 빈 문자열로 나간다.
- 존재 여부, 중복, 권한처럼 DB나 다른 도메인을 봐야 하는 검증은 Service에서 BusinessException으로 처리한다.

## 하지 않는 것

- URL에 `create`, `get`, `delete` 같은 동사나 대문자, 밑줄, 확장자를 쓰지 않는다.
- 조회 API를 POST로 만들거나 GET으로 데이터를 바꾸지 않는다.
- 식별자가 아닌 검색 조건을 경로 변수로 받지 않는다.
- Entity를 `@RequestBody`로 받거나 응답으로 내려주지 않는다.
- Service, Repository, Entity에 Swagger 어노테이션을 붙이지 않는다.
- Swagger의 `@ApiResponse`를 쓰지 않는다. 공통 응답 `global/response/ApiResponse`와 이름이 겹치고 에러 응답은 공통 형식으로 정해져 있다.
- Controller에서 if 문으로 입력을 검사해 ErrorResponse를 직접 만들지 않는다.
- `message` 없이 제약 어노테이션을 붙여 검증기 기본 문구를 그대로 내려주지 않는다.
- 사용자 입력 검증을 Service의 `@Validated`나 Entity 제약에 맡기지 않는다.

## 예시

아래 검증 코드는 `GlobalExceptionHandlerTest`의 테스트 Controller에서 가져왔다. 업무 Controller는 아직 없으므로 경로는 `/test/errors`를 쓴다.

```kotlin
data class VideoRequest(
    @field:Pattern(regexp = "https://(www\\.)?youtube\\.com/.+", message = VIDEO_URL_REASON)
    val videoUrl: String,
)

@PostMapping("/body")
fun body(
    @RequestBody @Valid request: VideoRequest,
): VideoRequest = request

@GetMapping("/param")
fun param(
    @RequestParam @Min(1, message = SIZE_REASON) size: Int,
): Int = size
```

- 본문 검증 실패는 `MethodArgumentNotValidException`, 파라미터 검증 실패는 `HandlerMethodValidationException`이 되고 둘 다 400 `INVALID_INPUT`으로 응답한다.
- `VIDEO_URL_REASON`이 응답의 `errors[0].reason`으로 그대로 나간다.

URL 형식 예시 (아직 구현된 업무 API는 없다)

| 동작 | Method | URL |
| --- | --- | --- |
| 영상의 댓글 목록 | GET | `/api/videos/{videoId}/comments?page=0&size=20` |
| 분석 요청 생성 | POST | `/api/analysis-requests` |
| 분석 요청 단건 조회 | GET | `/api/analysis-requests/{analysisRequestId}` |
