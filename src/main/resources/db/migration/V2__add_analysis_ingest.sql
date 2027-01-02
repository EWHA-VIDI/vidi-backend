-- 분석 결과 적재(VIDI-114)
-- 저장한 댓글로 다시 계산할 수 없는 값과, 댓글 페이지마다 군집 원문을 모두 비교해야 하는 공통 표현만 저장한다.
-- early_share는 다시 계산할 수 있지만 baseline_early_share와 같은 기준으로 비교하도록 파이프라인 값을 저장한다.
-- 라벨과 집계, 법령 관련 표현은 조회할 때 계산한다. 법령 표현은 규칙을 고치면 바로 반영하려는 것이다.

ALTER TABLE analysis_run
    ADD COLUMN source_run_id      VARCHAR(20)   NULL COMMENT '파이프라인 실행 ID(run_YYYYMMDDTHHMMSSZ), 중복 적재를 막는다',
    ADD COLUMN source_kind        VARCHAR(20)   NULL COMMENT 'SYNTHETIC, YOUTUBE',
    ADD COLUMN early_window_hours DECIMAL(5, 2) NULL COMMENT '집중 구간 길이(업로드 후 시간), 후보가 없으면 NULL',
    ADD COLUMN expires_at         DATETIME(6)   NULL COMMENT '수집 데이터 보관 기한(UTC)',
    ADD CONSTRAINT uk_analysis_run_source_run_id UNIQUE (source_run_id);

ALTER TABLE product
    ADD COLUMN dictionary_id VARCHAR(20) NULL COMMENT '제품 사전 ID(P0001)',
    ADD CONSTRAINT uk_product_dictionary_id UNIQUE (dictionary_id);

ALTER TABLE suspect_cluster
    ADD COLUMN early_share          DECIMAL(3, 2) NULL COMMENT '집중 구간에 달린 군집 댓글 비율',
    ADD COLUMN baseline_early_share DECIMAL(3, 2) NULL COMMENT '후보에 들지 않은 같은 제품 댓글의 집중 구간 비율, 그런 댓글이 없으면 NULL';

ALTER TABLE cluster_signal
    ADD COLUMN evidence VARCHAR(500) NULL COMMENT '탐지기가 만든 수치 근거 문장';

ALTER TABLE cluster_member
    ADD COLUMN similarity DECIMAL(3, 2) NULL COMMENT '군집 안 다른 계정 댓글과의 가장 높은 유사도, 비교할 댓글이 없으면 NULL',
    ADD COLUMN content    TEXT          NULL COMMENT '분석 당시 댓글 원문, comment.content는 다시 수집하면 바뀐다';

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
