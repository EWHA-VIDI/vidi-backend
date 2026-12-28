# 데모 배포 기본 설정

## 이번 범위

배포 방식, BE Dockerfile, FE의 SPA 배포 설정, 필요한 환경변수를 정리한다.
각 레포는 `.github/workflows/deploy.yml`에서 자기 서비스 배포만 시작한다. 배포 로직(`.github/workflows/deploy-service.yml`), 서버 compose 파일, 배포 스크립트(`deploy/`)는 [vidi-infra](https://github.com/EWHA-VIDI/vidi-infra)에서 관리한다.
FE SHA를 BE workflow에 입력해 두 앱을 함께 배포하지 않는다.

## 서버와 데이터

- EC2 한 대를 Public Subnet에 두고 Nginx/React와 Spring Boot를 실행한다.
- RDS for MySQL을 Private Subnet에 새로 만들고 EC2에서만 접속한다.
- S3는 수집 데이터 버킷과 가입 서류 버킷 두 개를 비공개로 두고, EC2는 S3 Gateway Endpoint로 접근한다.
- Cloudflare가 DNS와 HTTPS를 담당하고, EC2의 `cloudflared`(Cloudflare Tunnel)가 요청을 받아 FE로 넘긴다. EC2에는 인바운드 포트를 열지 않는다.
- ALB, NAT Gateway, Auto Scaling, Multi-AZ는 사용하지 않는다.

## 레포별 이미지

BE는 JDK 21 빌드 결과를 JRE 21 이미지에 넣는다.

```bash
./gradlew build
docker build -t vidi-backend:local .
```

FE는 [FE 레포](https://github.com/EWHA-VIDI/vidi-frontend)의 Dockerfile과 nginx.conf로
이미지를 직접 관리한다. FE 빌드에 BE 체크아웃이나 named context는 필요하지 않다.
FE Nginx는 SPA fallback과 `/api/` 프록시, Docker DNS의 백엔드 주소 갱신을 담당한다.
같은 Docker 네트워크에서 백엔드 호스트 이름을 `backend`, 포트를 `8080`으로 연결한다.
`cloudflared`가 FE로 요청을 넘길 때 `X-Forwarded-Proto: https`가 붙고, FE Nginx가 이 값을 BE로 전달한다.

## 환경변수와 비밀값

| 위치           | 값과 용도                                                                                        |
| -------------- | ------------------------------------------------------------------------------------------------ |
| BE 실행 환경   | SPRING_PROFILES_ACTIVE=prod, DB_HOST, DB_USERNAME, DB_PASSWORD, JWT_SECRET, JWT_ACCESS_TOKEN_EXPIRATION, CORS_ALLOWED_ORIGINS |
| FE 빌드 공개값 | VITE_API_BASE_URL=/api                                                                           |
| 배포 설정     | org secret AWS_ACCOUNT_ID (배포할 AWS 계정 ID), production Environment(배포 브랜치 main)          |

로컬 DB 값은 `.env.example`을 참고하고 실제 비밀값은 커밋하지 않는다.
CORS_ALLOWED_ORIGINS에는 브라우저에서 접속하는 배포 FE 주소를 `https://`까지 포함해 넣고, 여러 개면 쉼표로 구분한다.
같은 origin의 Nginx `/api/` 프록시로 연결해도 비워 두지 않는다. TLS가 프록시에서 끝나 BE는 요청을 http로 받으므로, 비워 두면 POST 같은 요청이 403으로 거부된다.
운영 비밀값과 앱 설정은 SSM Parameter Store `/vidi/prod/backend/<이름>`에 SecureString으로 둔다. DB_HOST처럼 인프라가 만든 값은 vidi-infra Terraform이 `/vidi/prod/infra/<이름>`에 자동으로 넣는다. 배포할 때 서버가 두 경로를 합쳐 주입하고, 같은 키가 양쪽에 있으면 배포를 멈춘다. SPRING_PROFILES_ACTIVE=prod는 서버 compose 파일이 넣는다.
배포할 때 그 커밋 `.env.example`의 키(`# 로컬 전용` 아래 제외)가 Parameter Store에 하나라도 없으면 배포 전에 멈춘다. 새 환경변수는 `.env.example`과 Parameter Store에 함께 추가한다. `scripts/prod-env-keys.sh`가 없는 커밋으로는 롤백할 수 없다. DB_HOST로 바꾸기 전 커밋(DB_URL을 요구)으로 수동 롤백하려면 먼저 `/vidi/prod/backend/DB_URL`을 등록하고, 롤백이 끝나면 지운다.
운영 키 목록은 `scripts/prod-env-keys.sh`가 출력하고, 배포 workflow와 CI 검사(`scripts/check-env-example.sh`)가 함께 쓴다. CI 검사는 yml과 `@Value`에서 쓰는 환경변수가 이 목록에 있는지 본다. Spring 이름 변환 바인딩으로만 들어오는 값은 직접 추가한다.
운영 DB 접속 주소는 `application-prod.yml`이 DB_HOST로 조립하며 `sslMode=VERIFY_IDENTITY`와 UTC 세션 설정을 넣는다. 호스트는 RDS 엔드포인트 주소 그대로라 인증서 이름과 맞는다. `sslMode`를 빼면 드라이버 기본값(`PREFERRED`)이라 인증서를 검증하지 않는다. 서울 리전 RDS 루트 CA는 이미지에 들어 있다(`docker/rds-ca/`). 다른 리전으로 옮기면 그 리전 묶음으로 바꾼다.
FE의 VITE 환경변수와 Docker build argument에 서버 비밀값을 넣지 않는다.

## 배포 흐름

1. main에 push되면 Backend Deploy가 Backend CI를 다시 실행하고, 통과하면 vidi-infra의 배포 workflow를 `@main`으로 부른다. 그사이 main에 더 새 커밋이 들어왔으면 건너뛴다.
2. GitHub Actions OIDC로 production Environment 전용 IAM Role을 받는다. 장기 AWS access key는 GitHub Secrets에 저장하지 않는다. 공개 레포라 로그의 계정 ID는 가린다.
3. ARM 러너에서 이미지를 빌드해 ECR `vidi-backend`에 커밋 SHA 태그로 올린다. 운영 EC2가 ARM(t4g)이다.
4. SSM 문서 `vidi-deploy-backend`에 커밋 SHA만 넘긴다. 서버는 새 이미지로 바꾸고, 헬스체크에 실패하면 이전 이미지로 되돌린다. 결과는 CloudWatch 로그 그룹 `/vidi/deploy`에서 읽는다. 컨테이너 로그는 공개 로그에 남기지 않으므로 서버에서 확인한다.

롤백은 Backend Deploy를 main에서 수동 실행하고 되돌릴 main 커밋 SHA를 넣는다. CI를 통과한 커밋만 받는다. 수동 실행 버튼은 deploy.yml이 기본 브랜치(develop)에 있어야 보인다. ECR에 남아 있는 이미지(최근 10개)는 다시 빌드하지 않고, 지워진 이미지는 그 커밋으로 다시 빌드한다.
배포 권한은 자기 ECR 저장소와 `vidi-deploy-backend` 문서로 제한되어 서버에서 다른 명령을 실행하거나 frontend를 배포할 수 없다.

## 확인 사항

- production Environment를 배포 workflow보다 먼저 만들고 배포 브랜치를 main으로 제한한다. 없으면 제한 없는 Environment가 자동으로 생긴다.
- main/develop 승인 2명·필수 CI·직접 push 금지는 팀에서 적용한 설정을 사용한다.
- 변경이 필요하면 저장소 관리자와 확인하며 이 PR에서 보호 규칙을 다시 변경하지 않는다.
- 실제 AWS 변수·IAM·Tunnel·RDS 연결은 첫 배포에서 검증한다.
- 배포 시 BE health UP, Nginx를 거친 `/healthz/backend`의 UP, FE healthz를 함께 확인한다.
- Flyway 변경은 백업과 역호환성을 확인하고 이미 적용한 migration을 되돌리지 않는다.
