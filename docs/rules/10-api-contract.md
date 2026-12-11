# API 계약

담당자: 김서현

## 규칙

- 본문이 있는 성공 응답은 `global/response/ApiResponse`로 감싸 `success`와 `data`를 내려준다.
- 본문이 없는 성공 응답은 `204 No Content`로 응답하고 ApiResponse를 쓰지 않는다.
- 실패 응답은 `global/response/ErrorResponse`로 내려주고 HTTP 상태는 ErrorCode의 status를 따른다.
- 에러 코드는 `global/error/ErrorCode`에 정의한 값만 사용하고, 응답의 `code`는 enum 이름이다.
- 요청 형식 검증 실패는 `INVALID_INPUT`과 `errors`로 내려주고, FE가 분기해야 하는 비즈니스 규칙 위반은 도메인 ErrorCode를 추가한다.
- `message`는 사용자에게 그대로 보여줄 수 있는 한국어 문장으로 작성하고 예외 메시지, 스택 트레이스, SQL 같은 내부 정보를 담지 않는다.
- `errors`는 필드 단위 검증 실패를 `field`, `reason`으로 담고 해당 없으면 빈 배열로 내려준다.
- 타입 변환 실패의 `reason`은 고정 문구로 내려주고, 클래스 단위 검증 실패는 `field`를 빈 문자열로 담는다.
- Spring이 만든 4xx 예외는 상태에 맞는 ErrorCode로, 맞는 코드가 없으면 `INVALID_INPUT`으로 응답하고 5xx와 반환값 검증 실패는 `INTERNAL_ERROR`로 응답한다.
- 사용자 입력 검증은 Controller에서 끝내고, 서비스·엔티티의 검증 실패(ConstraintViolationException)는 서버 오류로 보고 `INTERNAL_ERROR`로 응답한다.
- `traceId`는 응답 헤더 `X-Trace-Id`와 같은 요청 추적 ID로 로그에서 같은 요청을 찾을 때 사용하며, FE는 분기에 쓰지 않고 문의·디버깅 용도로만 사용한다.
- FE는 HTTP 상태와 `code`로 분기하고 `message`는 화면 표시에만 사용한다.
- 목록 응답은 Spring Data `Page`를 `PageResponse.from(page) { 응답 DTO 변환 }`으로 바꿔 `ApiResponse`의 `data`에 담는다.
- `page`는 0부터 시작하고 `hasNext`로 다음 페이지 여부를 알려준다.
- 비즈니스 실패는 `BusinessException(ErrorCode.X)`를 던지고, Controller에서 잡아 ErrorResponse를 직접 만들지 않는다.
- 인증·인가 실패도 Security의 EntryPoint와 AccessDeniedHandler가 같은 ErrorResponse 형식으로 내려준다.

## 인증 실패 코드

- `UNAUTHORIZED`: `Authorization: Bearer` 토큰이 없을 때 내려준다.
- `EXPIRED_TOKEN`: 서명은 올바르지만 유효 시간이 지난 토큰일 때 내려준다.
- `INVALID_TOKEN`: 서명이 맞지 않거나 형식이 잘못된 토큰일 때 내려준다.
- FE는 401이면 코드와 관계없이 refresh를 한 번 시도하고 원래 요청을 한 번만 다시 보낸다. refresh가 실패하면 세션을 지우고 로그인으로 보낸다.
- `/api/auth/**`(로그인·refresh·로그아웃)의 401은 refresh와 재시도 대상에서 뺀다. 로그인 실패가 refresh를 부르거나 기존 세션을 지우지 않게 하기 위해서다.
- 401 코드는 재발급 여부가 아니라 실패 사유를 구분하는 데 쓴다.
- `FORBIDDEN`(403)은 인증은 됐지만 권한이 없다는 뜻이므로 재발급이나 재로그인을 시도하지 않는다.

## 예시

### 성공 응답

```json
{
  "success": true,
  "data": {
    "videoId": "dQw4w9WgXcQ",
    "commentCount": 120
  }
}
```

### 실패 응답

```json
{
  "success": false,
  "code": "NOT_FOUND",
  "message": "요청한 리소스를 찾을 수 없습니다.",
  "errors": [],
  "traceId": "3f9a1c2b7d4e8f60"
}
```

### 토큰 만료 응답

```json
{
  "success": false,
  "code": "EXPIRED_TOKEN",
  "message": "로그인이 만료되었습니다. 다시 로그인해 주세요.",
  "errors": [],
  "traceId": "3f9a1c2b7d4e8f60"
}
```

### 검증 실패 응답

```json
{
  "success": false,
  "code": "INVALID_INPUT",
  "message": "입력값이 올바르지 않습니다.",
  "errors": [
    {
      "field": "videoUrl",
      "reason": "유튜브 영상 URL 형식이 아닙니다."
    }
  ],
  "traceId": "3f9a1c2b7d4e8f60"
}
```

### 목록 응답

```json
{
  "success": true,
  "data": {
    "content": [
      {
        "commentId": 1,
        "authorName": "viewer1"
      },
      {
        "commentId": 2,
        "authorName": "viewer2"
      }
    ],
    "page": 0,
    "size": 2,
    "totalElements": 5,
    "totalPages": 3,
    "hasNext": true
  }
}
```
