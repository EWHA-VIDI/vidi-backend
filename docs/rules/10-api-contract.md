# API 계약

담당자: 김서현

## 규칙

- 본문이 있는 성공 응답은 응답 DTO를 감싸지 않고 그대로 내려준다. `{ success, data }` 같은 공통 래퍼를 쓰지 않는다.
- 성공 여부는 HTTP 상태 코드로 구분한다.
- 본문이 없는 성공 응답은 `204 No Content`로 응답한다.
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
- 인증·인가 실패도 Security의 EntryPoint와 AccessDeniedHandler가 같은 ErrorResponse 형식으로 내려준다.
- 목록 응답은 Spring Data `Page`를 `PageResponse.from(page) { 응답 DTO 변환 }`으로 바꿔 그대로 내려준다.
- `page`는 0부터 시작하고 `hasNext`로 다음 페이지 여부를 알려준다.
- 비즈니스 실패는 `BusinessException(ErrorCode.X)`를 던지고, Controller에서 잡아 ErrorResponse를 직접 만들지 않는다.

## 인증 실패 코드

- `UNAUTHORIZED`: `Authorization: Bearer` 토큰이 없을 때 내려준다.
- `EXPIRED_TOKEN`: 서명은 올바르지만 유효 시간이 지난 토큰일 때 내려준다.
- `INVALID_TOKEN`: 서명이 맞지 않거나 형식이 잘못된 토큰일 때 내려준다.
- FE는 401이면 코드와 관계없이 refresh를 한 번 시도하고 원래 요청을 한 번만 다시 보낸다. refresh가 실패하면 세션을 지우고 로그인으로 보낸다.
- `/api/auth/**`(로그인·refresh·로그아웃)의 401은 refresh와 재시도 대상에서 뺀다. 로그인 실패가 refresh를 부르거나 기존 세션을 지우지 않게 하기 위해서다.
- 401 코드는 재발급 여부가 아니라 실패 사유를 구분하는 데 쓴다.
- `FORBIDDEN`(403)은 인증은 됐지만 권한이 없다는 뜻이므로 재발급이나 재로그인을 시도하지 않는다.

## API 변경 공유

- API 명세의 기준은 BE springdoc이 만드는 OpenAPI 문서이고 local에서 `/v3/api-docs`, `/swagger-ui/index.html`로 확인한다.
- FE는 로컬 BE를 실행한 뒤 `npm run api:generate`로 요청·응답 타입을 다시 만든다.
- API를 추가·수정·삭제한 PR은 PR 템플릿의 `API 변경 사항` 표에 Method, Endpoint, 설명을 적는다.
- 같은 PR에 요청·응답 예시나 Swagger 경로를 적고 Breaking Change 여부를 `있음` 또는 `없음`으로 표시한다.
- 응답 필드 삭제·이름 변경·타입 변경, 필수 요청 값 추가, URL·HTTP 메서드 변경, 에러 코드 삭제·의미 변경은 호환성 변경으로 본다.
- 호환성 변경은 커밋과 PR 제목의 type 또는 scope 뒤에 `!`를 붙이고 PR 본문에 FE가 바꿀 내용을 적는다.
- FE 수정이 필요하면 FE Jira Task를 따로 만들고 BE Task와 이슈 링크로 연결한다.
- 공통 응답 형식, 에러 코드, 인증 실패 코드를 바꿀 때는 이 문서를 두 레포에 같은 내용으로 PR을 올린다.
- 호환성 변경 없이 필드만 추가하는 변경도 PR의 `API 변경 사항` 표에 적는다.
- PR에 적지 않고 기존 응답 필드나 에러 코드를 지우거나 이름을 바꾸지 않는다.
- 호환성 변경을 `!` 없이 일반 feat나 fix 제목으로 병합하지 않는다.
- OpenAPI 문서에 없는 요청·응답 형식을 메신저나 구두로만 공유하지 않는다.

## 예시

### 성공 응답

```json
{
  "videoId": "dQw4w9WgXcQ",
  "commentCount": 120
}
```

### 실패 응답

```json
{
  "code": "NOT_FOUND",
  "message": "요청한 리소스를 찾을 수 없습니다.",
  "errors": [],
  "traceId": "3f9a1c2b7d4e8f60"
}
```

### 토큰 만료 응답

```json
{
  "code": "EXPIRED_TOKEN",
  "message": "로그인이 만료되었습니다. 다시 로그인해 주세요.",
  "errors": [],
  "traceId": "3f9a1c2b7d4e8f60"
}
```

### 검증 실패 응답

```json
{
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
```

- 같은 탭에서 동시에 발생한 refresh는 진행 중인 요청 하나를 공유한다. 로그인·로그아웃과 갱신의 쿠키 응답 순서를 보장한다. 서로 다른 탭의 동시 갱신은 먼저 성공한 요청만 세션 ID를 교체하며 이전 ID로 겹친 요청은 401을 받을 수 있다.

### 로그인 주체와 로그아웃 대상

- accessToken은 JWT이며 `sub`는 로그인 세션의 주체 식별자다. 같은 로그인 세션의 refresh에서는 유지되고, 새 로그인에서는 바뀐다. FE는 이를 세션 전환 판별에만 사용하며 권한 판정은 서버가 한다.
- 로그아웃의 `X-VIDI-Login`이 현재 쿠키의 로그인 주체와 다르면 서버는 다른 로그인 세션과 쿠키를 보존하고 204를 반환한다. FE는 요청을 시작한 로컬 세션만 지운다. 다른 탭에서 새로 로그인한 계정을 함께 로그아웃시키지 않는다.
