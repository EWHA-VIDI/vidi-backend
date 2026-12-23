# 에러와 예외

담당자: 김서현

## 규칙

- 에러 코드는 `global/error/ErrorCode` enum 한 곳에 정의한다.
- 새 코드는 FE가 기존 코드와 다르게 분기하거나 다른 문구를 보여줘야 할 때만 추가한다.
- enum 이름은 `대상_상황` 형태의 대문자 스네이크 케이스로 짓고 응답의 `code`로 그대로 나간다.
- `status`는 실패 의미에 맞는 HTTP 상태를 고르고 `message`는 화면에 그대로 보여줄 한국어 문장으로 쓴다.
- ErrorCode를 추가하면 [API 계약](10-api-contract.md)의 API 변경 공유에 따라 PR에 적고 FE와 공유한다.
- 비즈니스 규칙 실패는 Service에서 `BusinessException(ErrorCode.X)`를 던진다.
- 로그로 남길 상세 내용은 `message` 인자로 넘기고 응답 문구는 항상 `ErrorCode.message`를 쓴다.
- 필드 단위로 알려야 하는 실패는 `errors`에 `FieldError(field, reason)`를 담는다.
- 다른 예외를 감싸 던질 때는 `cause`에 원래 예외를 넘긴다.
- 같은 ErrorCode를 여러 곳에서 반복해 던질 때만 BusinessException을 상속한 예외를 만든다.
- 예외를 응답으로 바꾸는 일은 `GlobalExceptionHandler` 한 곳에서 한다. 인증·인가 실패만 Security의 EntryPoint와 AccessDeniedHandler가 응답을 만든다.
- 에러 응답의 `traceId`는 `GlobalExceptionHandler`가 MDC에서 채우므로 예외나 ErrorResponse에 직접 넣지 않는다.
- 5xx ErrorCode로 던진 BusinessException은 ERROR, 나머지는 WARN으로 원인 예외와 함께 로그를 남긴다.
- Spring 4xx, 검증 실패, ConstraintViolationException의 응답 코드는 [API 계약](10-api-contract.md)을 따른다.
- 새 프레임워크 예외를 매핑하면 API 계약의 규칙과 `GlobalExceptionHandlerTest`를 함께 수정한다.

## 하지 않는 것

- 사용자에게 알릴 실패를 `IllegalArgumentException`, `require`, `check`, `error`로 던지지 않는다. 이 예외는 500 `INTERNAL_ERROR`가 된다.
- `ResponseStatusException`이나 직접 만든 RuntimeException으로 HTTP 상태를 정하지 않는다.
- 이미 있는 코드와 뜻이 같은 ErrorCode를 새로 만들지 않는다.
- 이미 배포한 ErrorCode의 이름이나 의미를 공유 없이 바꾸지 않는다. 바꿀 때는 API 계약의 API 변경 공유를 따른다.
- 로그용 `message`에 토큰, 비밀번호, 개인정보를 넣지 않는다. 이 값은 warn 로그에 그대로 남는다.
- Controller나 Service에서 예외를 잡아 ErrorResponse를 직접 만들지 않는다.
- 예외를 잡은 뒤 로그 없이 무시하거나 `null`로 바꿔 실패를 숨기지 않는다.

## 예시

ErrorCode 정의 (`global/error/ErrorCode.kt`, 항목 일부)

```kotlin
enum class ErrorCode(
    val status: HttpStatus,
    val message: String,
) {
    NOT_FOUND(HttpStatus.NOT_FOUND, "요청한 리소스를 찾을 수 없습니다."),
}
```

BusinessException 정의 (`global/error/BusinessException.kt`)

```kotlin
// message는 로그에만 남기고 응답에는 항상 errorCode.message를 쓴다.
open class BusinessException(
    val errorCode: ErrorCode,
    val errors: List<FieldError> = emptyList(),
    message: String = errorCode.message,
    cause: Throwable? = null,
) : RuntimeException(message, cause)
```

던지는 쪽 (`GlobalExceptionHandlerTest`의 테스트 Controller)

```kotlin
throw BusinessException(ErrorCode.NOT_FOUND, message = "video-42 not found")
```

- 응답은 `404`, `"code": "NOT_FOUND"`, `"message": "요청한 리소스를 찾을 수 없습니다."`이고 `video-42`는 응답에 나가지 않는다. `traceId`에는 요청의 traceId가 채워진다.

처리하는 쪽 (`global/error/GlobalExceptionHandler.kt`)

```kotlin
@ExceptionHandler(BusinessException::class)
fun handleBusiness(e: BusinessException): ResponseEntity<ErrorResponse> {
    if (e.errorCode.status.is5xxServerError) {
        log.error("BusinessException: code={}, message={}", e.errorCode.name, e.message, e)
    } else {
        log.warn("BusinessException: code={}, message={}", e.errorCode.name, e.message, e)
    }
    return respond(e.errorCode, e.errors)
}
```
