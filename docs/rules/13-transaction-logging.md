# 트랜잭션 및 로깅

담당자: 김서현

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

### 하지 않는 것

- 로그 문장에 traceId를 직접 이어 붙이지 않고 MDC와 로그 패턴에 맡긴다.
- 형식을 검사하지 않은 요청 헤더 값을 MDC나 응답 헤더에 그대로 넣지 않는다.
- MDC에 값을 넣고 지우지 않은 채 스레드를 반환하지 않는다.
- 비밀번호, 토큰, 개인정보를 로그에 남기지 않는다.

### 예시

```text
2026-11-17T13:05:42.118Z WARN  [3f9a1c2b7d4e8f60] [http-nio-8080-exec-1] c.v.g.error.GlobalExceptionHandler - BusinessException: code=NOT_FOUND, message=요청한 리소스를 찾을 수 없습니다.
```

- 위 로그는 `X-Trace-Id: 3f9a1c2b7d4e8f60` 헤더와 `"traceId": "3f9a1c2b7d4e8f60"` 응답을 받은 요청에서 남는다.
