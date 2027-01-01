-- 조사관이 후보별로 관리자에게 보내는 의견. 조사 결과와 달리 보낼 때마다 한 건씩 쌓인다.

CREATE TABLE candidate_feedback (
    feedback_id     BIGINT      NOT NULL AUTO_INCREMENT,
    investigator_id BIGINT      NOT NULL,
    cluster_id      BIGINT      NOT NULL,
    content         TEXT        NOT NULL,
    created_at      DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (feedback_id),
    KEY idx_candidate_feedback_cluster_created_at (cluster_id, created_at),
    CONSTRAINT fk_candidate_feedback_investigator FOREIGN KEY (investigator_id) REFERENCES member (member_id),
    CONSTRAINT fk_candidate_feedback_cluster FOREIGN KEY (cluster_id) REFERENCES suspect_cluster (cluster_id)
);
