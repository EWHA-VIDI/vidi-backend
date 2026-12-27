#!/bin/bash
# application.yml, application-prod.yml, 코드의 @Value가 쓰는 환경변수가 .env.example에 있는지 검사한다.
# 운영 배포는 .env.example의 키(로컬 전용 구역 제외)가 Parameter Store에 있는지 확인하므로, 여기 빠지면 배포 검사도 빠진다.
# Spring 이름 변환 바인딩(VIDI_CORS_... 같은 이름)으로만 들어오는 값은 찾지 못한다.
set -euo pipefail

keys=$(grep -oE '^[A-Z][A-Z0-9_]*=' .env.example | tr -d '=' | sort -u)
used=$(
  {
    grep -ohE '[$][{][A-Z][A-Z0-9_]*' \
      src/main/resources/application.yml src/main/resources/application-prod.yml || true
    # Kotlin에서는 @Value 안만 본다. 다른 ${...}는 문자열 템플릿이다.
    grep -rhoE '@Value[(]"[^"]*"' src/main/kotlin | grep -oE '[{][A-Z][A-Z0-9_]*' || true
  } | grep -oE '[A-Z][A-Z0-9_]*$' | sort -u
)

missing=$(comm -23 <(echo "$used") <(echo "$keys") | grep -v '^$' || true)
if [ -n "$missing" ]; then
  echo "::error::.env.example에 없는 환경변수가 있습니다. 이름과 용도를 .env.example과 README에 추가하세요."
  echo "$missing"
  exit 1
fi
echo ".env.example 확인: 사용하는 환경변수 $(echo "$used" | grep -c .)개가 모두 있습니다."
