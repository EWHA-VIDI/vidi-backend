# Flyway

담당자: 김미리

## 규칙

- 마이그레이션은 `src/main/resources/db/migration`에 둔다.
- 파일 이름은 `V<번호>__<영문_snake_case_설명>.sql`로 짓는다. 예: `V2__add_evidence_view_log.sql`
- 번호는 develop의 마지막 번호에 1을 더한 정수를 쓴다. PR을 올리기 직전에 develop을 다시 받아 번호가 겹치지 않는지 확인한다.
- 테이블과 컬럼 이름은 영문 snake_case로 쓰고, ERD의 한글 논리명은 `COMMENT`로 남기지 않아도 된다.
- PK 컬럼은 `<테이블>_id`로 짓고 자동 증가 ID는 `BIGINT AUTO_INCREMENT`를 쓴다. 테이블 이름이 길면 ERD에서 정한 짧은 이름을 쓴다. 예: `candidate_review` → `review_id`
- 다른 테이블의 FK 컬럼도 PK와 같은 이름을 쓴다. 조인할 때 어느 테이블의 ID인지 컬럼 이름만 보고 알 수 있게 하기 위해서다. Entity에서는 `id` 프로퍼티에 `@Column(name = "<테이블>_id")`로 연결한다 ([21-entity-dto](21-entity-dto.md)).
- FK 제약은 `fk_<테이블>_<참조 대상>`, 유니크 제약은 `uk_<테이블>_<컬럼>`, 인덱스는 `idx_<테이블>_<컬럼>`으로 이름 짓는다. 컬럼이 여러 개면 `_id`를 뺀 컬럼 이름을 순서대로 모두 잇는다. 예: `(cluster_id, comment_id)` → `uk_cluster_member_cluster_comment`
- 시각 컬럼은 `DATETIME(6)`, 생성·수정 시각의 기본값은 `CURRENT_TIMESTAMP(6)`을 쓴다.
- enum 값은 `VARCHAR`로 저장하고 가능한 값을 `COMMENT`에 적는다.
- 스키마를 바꾸면 같은 PR에서 Entity도 함께 고치고 `ddl-auto=validate`로 애플리케이션이 뜨는지 확인한다.
- 머지된 마이그레이션을 고쳐야 하면 새 번호의 마이그레이션을 추가한다.
- 마이그레이션 안에 운영 데이터를 지우는 `DELETE`, `DROP TABLE`을 넣을 때는 PR 본문에 이유와 지워지는 범위를 적고 팀원 승인을 받는다.

## 하지 않는 것

- develop에 머지된 마이그레이션 파일을 수정하거나 지우지 않는다. 이미 적용된 DB에서 체크섬 검증이 실패한다.
- `ddl-auto`를 `update`, `create`로 바꿔 스키마를 만들지 않는다.
- 한 마이그레이션에 서로 관계없는 변경을 섞지 않는다.
- 로컬 DB를 맞추려고 `flyway_schema_history`를 직접 고치지 않는다. 로컬은 볼륨을 지우고 다시 띄운다 (`docker compose down -v`).

## 예시

```sql
-- V1__init.sql 일부
CREATE TABLE comment (
    comment_id        VARCHAR(67) NOT NULL COMMENT '가명 댓글 ID',
    video_id          VARCHAR(20) NOT NULL,
    content           TEXT        NOT NULL,
    like_count        INT         NOT NULL DEFAULT 0,
    published_at      DATETIME(6) NOT NULL,
    PRIMARY KEY (comment_id),
    KEY idx_comment_video (video_id),
    CONSTRAINT fk_comment_video FOREIGN KEY (video_id) REFERENCES video (video_id)
);
```
