# 문제 유형별 표본과 규칙

경로는 docs/rules 기준이다. 파일 이름만으로 판단하지 말고 변경 동작과 실제 원인을 확인한다.

- 응답 계약·예외는 해당 응답 경로를 바꾼 PR에서 10-api-contract.md, 11-error-exception.md, 12-api-design.md와 비교한다.
- 롤백·동시 변경은 같은 자원을 쓰는 경로를 변경한 PR에서 13-transaction-logging.md와 비교한다. 목록 조회만 바꾼 PR은 제외한다.
- 도메인 의존과 DTO는 레이어 경계를 바꾼 PR에서 20-package-structure.md, 21-entity-dto.md를 확인한다.
- 스키마·테스트·정적 검사는 해당 변경에만 22-flyway.md, 23-testing.md, 01-setup-lint.md를 각각 대조한다.
- 인증·권한은 보호 경로, 역할과 자원 접근 조건을 변경한 PR에서 10-api-contract.md, 11-error-exception.md와 review-api의 요청 흐름 검토 절차를 대조한다.
