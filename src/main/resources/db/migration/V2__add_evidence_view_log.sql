-- 증거 상세 열람 기록. 열람 시각은 created_at이다.

CREATE TABLE evidence_view_log (
    evidence_view_log_id BIGINT      NOT NULL AUTO_INCREMENT,
    viewer_id            BIGINT      NOT NULL,
    cluster_id           BIGINT      NOT NULL,
    view_type            VARCHAR(20) NOT NULL COMMENT 'COMMENTS, TIMELINE, ACCOUNTS',
    created_at           DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (evidence_view_log_id),
    KEY idx_evidence_view_log_created_at (created_at),
    CONSTRAINT fk_evidence_view_log_viewer FOREIGN KEY (viewer_id) REFERENCES member (member_id),
    CONSTRAINT fk_evidence_view_log_cluster FOREIGN KEY (cluster_id) REFERENCES suspect_cluster (cluster_id)
);
