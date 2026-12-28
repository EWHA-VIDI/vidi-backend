#!/bin/bash
# 운영 필수 환경변수 이름을 한 줄에 하나씩 출력한다. 기준은 .env.example의 # 로컬 전용 위 키다.
# scripts/check-env-example.sh와 vidi-infra 배포 workflow가 함께 쓴다.
set -euo pipefail

cd "$(dirname "$0")/.."
awk '/^# 로컬 전용/ { exit } /^[A-Z][A-Z0-9_]*=/ { sub(/=.*/, ""); print }' .env.example
