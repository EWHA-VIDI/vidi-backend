#!/bin/bash
# 운영에서 쓰는 환경변수가 .env.example 운영 구역(# 로컬 전용 위)에 있는지 검사한다.
# Spring 이름 변환 바인딩으로만 들어오는 값은 찾지 못한다.
set -euo pipefail

ENV_FILE=.env.example
YML_FILES=(src/main/resources/application.yml src/main/resources/application-prod.yml)

for f in "$ENV_FILE" "${YML_FILES[@]}"; do
  [ -f "$f" ] || { echo "::error::$f 파일이 없습니다."; exit 1; }
done

# 배포 workflow(vidi-infra deploy-service.yml)와 같은 규칙으로 운영 키를 뽑는다.
prod_keys=$(awk '/^# 로컬 전용/ { exit } /^[A-Z][A-Z0-9_]*=/ { sub(/=.*/, ""); print }' "$ENV_FILE" | sort -u)

# grep의 매치 없음(1)은 허용하고 오류(2)는 실패시킨다.
match() { grep "$@" || [ $? -eq 1 ]; }

used=$(
  {
    match -ohE '[$][{][A-Z][A-Z0-9_]*' "${YML_FILES[@]}" || exit 1
    # Kotlin은 @Value 안만 본다. 여러 줄 @Value를 위해 줄을 합친다.
    find src/main/kotlin -name '*.kt' -print0 | xargs -0 cat | tr '\n' ' ' |
      match -oE '@Value[(][[:space:]]*"[^"]*"' | match -oE '[{][A-Z][A-Z0-9_]*'
  } | match -oE '[A-Z][A-Z0-9_]*$' | sort -u
)

missing=$(comm -23 <(echo "$used") <(echo "$prod_keys") | match -v '^$')
if [ -n "$missing" ]; then
  echo "::error::운영에서 쓰는 환경변수가 .env.example 운영 구역(# 로컬 전용 위)에 없습니다. 이름과 용도를 .env.example과 README에 추가하세요."
  echo "$missing"
  exit 1
fi
echo ".env.example 확인: 운영에서 쓰는 환경변수 $(echo "$used" | match -c .)개가 운영 구역에 모두 있습니다."
