# 트랜잭션 및 로깅

담당자: 김서현

## 트랜잭션

### 규칙

- 트랜잭션 경계는 Service와 Facade에 두고 서비스 이름과 역할은 [패키지 구조](20-package-structure.md)를 따른다.
- QueryService는 클래스에 `@Transactional(readOnly = true)`를 붙이고 메서드마다 반복하지 않는다.
- 변경 서비스는 데이터를 바꾸는 public 메서드에 `@Transactional`을 붙인다.
- Facade가 여러 도메인의 변경을 한 번에 커밋하거나 되돌려야 할 때만 Facade 메서드에 `@Transactional`을 붙인다.
- `@Transactional`은 다른 빈이 Spring 프록시를 거쳐 호출할 때만 적용된다.
- 같은 클래스 안에서 부르는 메서드에는 `@Transactional`이 적용되지 않으므로 트랜잭션이 필요한 메서드는 다른 빈으로 나누거나 처음 호출되는 public 메서드에 붙인다.
- `open-in-view=false`이므로 지연 로딩과 응답 DTO 변환은 트랜잭션 안의 Service에서 끝낸다.
- BusinessException은 RuntimeException이므로 던지면 트랜잭션이 롤백된다.
- RuntimeException이 아닌 예외로 롤백해야 하면 `rollbackFor`를 지정하거나 BusinessException으로 감싼다.

### 하지 않는 것

- Controller와 Repository에 `@Transactional`을 붙이지 않는다.
- QueryService에서 데이터를 바꾸거나 readOnly 클래스 안에 쓰기 메서드를 섞지 않는다.
- private 메서드나 같은 클래스 내부 호출에 `@Transactional`을 붙여 트랜잭션을 기대하지 않는다.
- YouTube API 같은 외부 호출을 트랜잭션 안에서 기다리지 않는다.
- 트랜잭션 안에서 예외를 잡아 무시하고 커밋되기를 기대하지 않는다.

### 예시

아직 도메인 서비스 코드는 없으므로 형식만 보인다.

```kotlin
@Service
@Transactional(readOnly = true)
class MemberQueryService(
    private val memberRepository: MemberRepository,
) {
    fun getMember(memberId: Long): MemberResponse =
        memberRepository.findByIdOrNull(memberId)?.let(MemberResponse::from)
            ?: throw BusinessException(ErrorCode.NOT_FOUND)
}
```

```kotlin
// 하지 않는다: saveAll이 this.save를 부르면 프록시를 거치지 않아 save의 @Transactional이 적용되지 않는다.
fun saveAll(requests: List<CommentRequest>) = requests.forEach { save(it) }

@Transactional
fun save(request: CommentRequest) { ... }
```

## 로깅

### 규칙

- 모든 HTTP 요청은 `global/logging/TraceIdFilter`가 traceId를 정하고 요청이 끝날 때까지 MDC `traceId`에 둔다.
- TraceIdFilter는 가장 높은 우선순위로 Spring Security보다 먼저 실행하고 요청이 끝나면 finally에서 MDC를 지운다.
- 요청 헤더 `X-Trace-Id`가 영문, 숫자, 하이픈으로만 된 8~64자면 그대로 쓰고 아니면 새로 만든다.
- 새 traceId는 UUID에서 하이픈을 뺀 앞 16자로 만든다.
- traceId는 응답 헤더 `X-Trace-Id`와 ErrorResponse의 `traceId`로 함께 내려준다.
- 콘솔 로그 패턴은 `logback-spring.xml`에서 관리하고 레벨 뒤에 `[%X{traceId:-}]`를 둔다.
- 요청 밖에서 남는 로그(기동, 스케줄러)는 traceId 자리를 비워 둔다.
- 장애 문의를 받으면 에러 응답의 `traceId`로 로그를 검색해 같은 요청의 로그를 모두 찾는다.
- 로그 패턴과 레벨 같은 로그 설정 변경은 설정 담당자와 협의한다.
- ERROR는 처리하지 못해 500 `INTERNAL_ERROR`로 응답한 예외에 쓰고 HTTP 메서드, 요청 URI, 스택 트레이스를 남긴다.
- WARN은 예상한 비즈니스 실패에 쓰고 `BusinessException`의 code, 로그용 message, 원인 예외를 남긴다. 5xx ErrorCode의 BusinessException은 ERROR로 남긴다.
- 서비스·엔티티의 ConstraintViolationException과 반환값 검증 실패는 서버 오류이므로 ERROR로 남긴다.
- 입력 검증 실패, 404, 405, 401, 403은 응답으로 충분하므로 별도 로그를 남기지 않는다.
- 그 밖에 Spring이 만든 4xx는 WARN으로 HTTP 메서드, 요청 URI, 상태, 예외 클래스만 남긴다.
- INFO는 운영에서 흐름을 추적할 상태 변화에 쓴다. prod의 `com.vidi` 레벨은 INFO다.
- DEBUG는 개발 중 확인용으로 쓰고 local에서만 `com.vidi`와 `org.hibernate.SQL`을 DEBUG로 본다.
- 예외는 로그 호출의 마지막 인자로 넘겨 스택 트레이스를 남긴다.
- 로그 메시지는 SLF4J의 `{}` 자리표시자로 값을 넣는다.
- 요청 URI는 쿼리 문자열 없이 `request.requestURI`로 남긴다.
- 예외 로그는 GlobalExceptionHandler에서 한 번만 남긴다.

### 하지 않는 것

- 로그 문장에 traceId를 직접 이어 붙이지 않고 MDC와 로그 패턴에 맡긴다.
- 형식을 검사하지 않은 요청 헤더 값을 MDC나 응답 헤더에 그대로 넣지 않는다.
- MDC에 값을 넣고 지우지 않은 채 스레드를 반환하지 않는다.
- 비밀번호, 토큰, 개인정보를 로그에 남기지 않는다.
- `Authorization` 헤더, JWT, `.env` 값, 이메일, 댓글 작성자 식별 정보를 로그 메시지나 예외 메시지에 넣지 않는다.
- 예외를 잡아 로그를 남기고 다시 던져 같은 예외를 여러 번 기록하지 않는다.
- 사용자 입력 실패나 비즈니스 실패를 ERROR로 남기지 않는다.
- prod에서 SQL이나 바인딩 값 로그를 켜지 않는다.

### 예시

```text
2026-11-17T13:05:42.118Z WARN  [3f9a1c2b7d4e8f60] [http-nio-8080-exec-1] c.v.g.error.GlobalExceptionHandler - BusinessException: code=NOT_FOUND, message=요청한 리소스를 찾을 수 없습니다.
```

- 위 로그는 `X-Trace-Id: 3f9a1c2b7d4e8f60` 헤더와 `"traceId": "3f9a1c2b7d4e8f60"` 응답을 받은 요청에서 남는다.

레벨별 로그 호출 (`global/error/GlobalExceptionHandler.kt`)

```kotlin
// WARN: 예상한 비즈니스 실패, 원인 예외가 있으면 함께 남긴다
log.warn("BusinessException: code={}, message={}", e.errorCode.name, e.message, e)

// ERROR: 처리하지 못한 예외, 마지막 인자 e로 스택 트레이스를 남긴다
log.error("Unhandled exception: {} {}", request.method, request.requestURI, e)
```
