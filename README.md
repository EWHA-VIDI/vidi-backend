# VIDI Backend

광고 표시가 없는 유튜브 후기 댓글의 조직적 바이럴 의심 패턴을 근거와 함께 조사하는 도구다.
점수는 패턴의 강도이며 최종 판단은 사람이 한다.

## 로컬 실행

JDK 21과 Docker Compose v2를 사용한다. MySQL 8.4를 사용하며 H2로 대체하지 않는다.

```bash
cp .env.example .env
# .env의 DB_PASSWORD에 로컬 개발용 비밀번호를 입력한다.
docker compose up -d --wait
./gradlew build
./gradlew bootRun
```

PowerShell에서는 `Copy-Item .env.example .env`와 `./gradlew.bat`을 사용한다.
local 프로필은 작업 디렉터리의 `.env`를 Java properties 형식으로 자동으로 읽는다.
값은 `KEY=value`로 작성하고 따옴표로 감싸거나 `export`를 붙이지 않는다.
Compose와 properties에서 해석이 달라지는 `$`, 역슬래시 등은 로컬 비밀번호에서 피한다.
이미 주입한 운영체제 환경변수가 있으면 `.env`보다 우선한다.
MySQL root 비밀번호는 최초 초기화 때 자동 생성하며 앱은 DB_USERNAME 계정만 사용한다.
prod 프로필은 `.env`를 읽지 않고 배포 환경에서 주입한 값을 사용한다.
기본 프로필은 `local`이고 운영에서는 `SPRING_PROFILES_ACTIVE=prod`를 명시한다.
로컬 MySQL 포트 기본값은 3307이다. 바꿀 때는 `.env`의 DB_PORT만 고치면 compose와 접속 주소에 함께 반영된다.
DB 접속 정보는 DB_URL 대신 DB_HOST와 DB_PORT로 받는다. 기존 `.env`에 DB_URL만 있으면 그 값은 무시되고 기본 로컬 DB(127.0.0.1:3307)에 붙으므로, 다른 DB를 쓰던 경우 DB_HOST와 DB_PORT로 옮긴다.
`JWT_SECRET`은 JWT 서명 비밀키로 32바이트 이상이어야 하며 prod에서는 반드시 주입한다.
local에서 `JWT_SECRET`을 지정하지 않으면 개발용 기본값을 사용하므로 배포 환경에 재사용하지 않는다.
`JWT_ACCESS_TOKEN_EXPIRATION`은 Access Token 유효 시간이며 기본값은 `30m`이다.
`CORS_ALLOWED_ORIGINS`는 API 호출을 허용할 FE 주소 목록이며 쉼표로 구분한다.
local 기본값은 Vite 개발 서버 `http://localhost:5173`, `http://127.0.0.1:5173`이고 prod 기본값은 비어 있다.
상태 확인은 `curl --fail http://localhost:8080/actuator/health`로 한다.
토큰 없음, 만료, 잘못된 토큰은 각각 `UNAUTHORIZED`, `EXPIRED_TOKEN`, `INVALID_TOKEN` 코드로 구분한다.
인증 없이 여는 경로는 `/api/auth/**`, `/actuator/health`, local의 Swagger 문서 경로다.
로그인 API가 준비되기 전 외부 서비스로 공개하지 않는다.

## 검사

```bash
./gradlew build test ktlintCheck detekt
./gradlew ktlintFormat
```

테스트는 로컬 MySQL과 `.env` 설정으로 실행하며 DB가 먼저 준비되어야 한다.
prod 프로필 접근 테스트도 테스트 설정에서만 `.env`를 읽으며 실제 prod 설정은 변경하지 않는다.
Flyway는 `src/main/resources/db/migration`의 버전 마이그레이션을 실행한다.
초기 뼈대에는 테이블을 만들지 않는다. 도메인 담당자가 스키마와 migration을 함께 추가한다.
Hibernate `ddl-auto=validate`를 유지하며 기존 migration을 수정하지 않는다.
UTC로 DB 세션·JDBC·Jackson·로그를 통일하고 날짜는 ISO-8601 문자열로 직렬화한다.
Swagger는 local에서만 켜며 `/v3/api-docs`, `/swagger-ui/index.html`을 인증 없이 읽는다.
이 예외는 local이고 prod가 아닌 경우에만 적용하며 업무 API의 기본 인증은 유지한다.
로컬 BE 실행 후 FE에서 `npm run api:generate`를 실행해 타입을 생성한다.

## 구조

`global`은 공통 설정, `domain/<도메인>`은 controller, service, repository, entity, dto를 둔다.
회원 도메인은 ERD의 member 테이블과 맞춰 `domain/member`를 사용한다.
조회 서비스와 변경 서비스는 분리하고 다른 도메인의 Repository를 직접 사용하지 않는다.
작업 전에 `AGENTS.md`와 관련 규칙 파일을 읽는다.
팀원 환경에서의 실행과 2인 리뷰는 PR 체크리스트에서 별도로 확인한다.

## 배포

[컨테이너·OIDC·ECR·SSM 배포 설정](docs/deployment.md)을 사용한다.
FE Dockerfile과 Nginx 설정은 FE 레포에서 관리한다.
배포 workflow는 GitHub 조직 secret `AWS_ACCOUNT_ID`(배포할 AWS 계정 ID)를 쓴다. 앱 설정이 아니라 로컬 실행과 `.env`에는 필요 없다.
`.env.example`의 키는 `# 로컬 전용` 구역을 빼고 모두 운영 Parameter Store에도 있어야 배포된다.
