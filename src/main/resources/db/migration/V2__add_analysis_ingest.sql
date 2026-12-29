-- 분석 결과 적재(VIDI-114)
-- - source_run_id: 파이프라인 실행 ID. 같은 실행을 두 번 적재하지 않게 막는다.
-- - dictionary_id: 제품 사전의 제품 ID. 파이프라인 결과와 product를 잇는다.
-- - 나머지 컬럼과 표: 파이프라인이 계산한 증거 값. 적재는 한 번이고 조회는 여러 번이라 조회할 때 다시 계산하지 않는다.

ALTER TABLE analysis_run
    ADD COLUMN source_run_id VARCHAR(20) NULL COMMENT '파이프라인 실행 ID(run_YYYYMMDDTHHMMSSZ)',
    ADD COLUMN expires_at    DATETIME(6) NULL COMMENT '수집 데이터 보관 기한(UTC)',
    ADD CONSTRAINT uk_analysis_run_source_run_id UNIQUE (source_run_id);

ALTER TABLE product
    ADD COLUMN dictionary_id VARCHAR(20) NULL COMMENT '제품 사전 ID(P0001)',
    ADD CONSTRAINT uk_product_dictionary_id UNIQUE (dictionary_id);

ALTER TABLE suspect_cluster
    ADD COLUMN early_share          DECIMAL(3, 2) NULL COMMENT '집중 구간에 달린 군집 댓글 비율',
    ADD COLUMN baseline_early_share DECIMAL(3, 2) NULL COMMENT '후보에 들지 않은 같은 제품 댓글의 집중 구간 비율, 그런 댓글이 없으면 NULL';

ALTER TABLE cluster_signal
    ADD COLUMN is_met   BOOLEAN      NULL COMMENT '신호 기준 충족 여부',
    ADD COLUMN evidence VARCHAR(500) NULL COMMENT '수치 근거 문장, 여러 개면 줄바꿈으로 구분';

ALTER TABLE cluster_member
    ADD COLUMN similarity           DECIMAL(3, 2) NULL COMMENT '군집 안 다른 계정 댓글과의 가장 높은 유사도, 비교할 댓글이 없으면 NULL',
    ADD COLUMN account_label        VARCHAR(20)   NULL COMMENT '군집 안에서만 쓰는 익명 계정 라벨(계정 A)',
    ADD COLUMN video_label          VARCHAR(20)   NULL COMMENT '군집 안 영상 라벨(V1)',
    ADD COLUMN minutes_after_upload INT           NULL COMMENT '영상 업로드 후 경과 시간(분)',
    ADD COLUMN content              TEXT          NULL COMMENT '분석 당시 댓글 원문, comment.content는 다시 수집하면 바뀐다';

-- 다른 계정 댓글에도 나온 표현의 위치. cluster_member.content의 UTF-16 인덱스다.
CREATE TABLE cluster_member_expression (
    member_expression_id BIGINT NOT NULL AUTO_INCREMENT,
    cluster_member_id    BIGINT NOT NULL,
    start_index          INT    NOT NULL,
    end_index            INT    NOT NULL COMMENT '이 위치의 글자는 포함하지 않는다',
    PRIMARY KEY (member_expression_id),
    UNIQUE KEY uk_cluster_member_expression_cluster_member_start_index (cluster_member_id, start_index),
    CONSTRAINT fk_cluster_member_expression_cluster_member FOREIGN KEY (cluster_member_id) REFERENCES cluster_member (cluster_member_id)
);

CREATE TABLE cluster_video (
    cluster_video_id BIGINT      NOT NULL AUTO_INCREMENT,
    cluster_id       BIGINT      NOT NULL,
    video_id         VARCHAR(20) NOT NULL,
    label            VARCHAR(20) NOT NULL COMMENT '계정 수가 많은 순서로 V1부터',
    account_count    INT         NOT NULL COMMENT '이 군집에서 댓글을 단 계정 수',
    PRIMARY KEY (cluster_video_id),
    UNIQUE KEY uk_cluster_video_cluster_video (cluster_id, video_id),
    CONSTRAINT fk_cluster_video_cluster FOREIGN KEY (cluster_id) REFERENCES suspect_cluster (cluster_id),
    CONSTRAINT fk_cluster_video_video FOREIGN KEY (video_id) REFERENCES video (video_id)
);

CREATE TABLE cluster_account (
    cluster_account_id BIGINT      NOT NULL AUTO_INCREMENT,
    cluster_id         BIGINT      NOT NULL,
    label              VARCHAR(20) NOT NULL COMMENT 'cluster_member.account_label과 같은 라벨',
    account_age_days   INT         NULL     COMMENT '군집의 첫 댓글 때 채널을 만든 지 지난 일수, 모르면 NULL',
    comment_count      INT         NOT NULL,
    video_count        INT         NOT NULL,
    PRIMARY KEY (cluster_account_id),
    UNIQUE KEY uk_cluster_account_cluster_label (cluster_id, label),
    CONSTRAINT fk_cluster_account_cluster FOREIGN KEY (cluster_id) REFERENCES suspect_cluster (cluster_id)
);

CREATE TABLE cluster_time_bucket (
    time_bucket_id BIGINT NOT NULL AUTO_INCREMENT,
    cluster_id     BIGINT NOT NULL,
    from_hour      INT    NOT NULL COMMENT '업로드 후 시간, 구간 폭은 1시간',
    comment_count  INT    NOT NULL,
    PRIMARY KEY (time_bucket_id),
    UNIQUE KEY uk_cluster_time_bucket_cluster_from_hour (cluster_id, from_hour),
    CONSTRAINT fk_cluster_time_bucket_cluster FOREIGN KEY (cluster_id) REFERENCES suspect_cluster (cluster_id)
);

-- 조항 내용은 법령 참조 표에 있어 표현 유형만 저장한다.
CREATE TABLE cluster_law_match (
    law_match_id    BIGINT      NOT NULL AUTO_INCREMENT,
    cluster_id      BIGINT      NOT NULL,
    expression_type VARCHAR(50) NOT NULL COMMENT '법령 참조 표의 표현 유형(의약품 오인 표현)',
    comment_count   INT         NOT NULL COMMENT '이 유형 표현이 나온 댓글 수',
    PRIMARY KEY (law_match_id),
    UNIQUE KEY uk_cluster_law_match_cluster_expression_type (cluster_id, expression_type),
    CONSTRAINT fk_cluster_law_match_cluster FOREIGN KEY (cluster_id) REFERENCES suspect_cluster (cluster_id)
);

CREATE TABLE cluster_law_expression (
    law_expression_id BIGINT      NOT NULL AUTO_INCREMENT,
    law_match_id      BIGINT      NOT NULL,
    comment_id        VARCHAR(67) NOT NULL,
    content           TEXT        NOT NULL COMMENT '댓글에서 일치한 부분',
    PRIMARY KEY (law_expression_id),
    CONSTRAINT fk_cluster_law_expression_law_match FOREIGN KEY (law_match_id) REFERENCES cluster_law_match (law_match_id),
    CONSTRAINT fk_cluster_law_expression_comment FOREIGN KEY (comment_id) REFERENCES comment (comment_id)
);
