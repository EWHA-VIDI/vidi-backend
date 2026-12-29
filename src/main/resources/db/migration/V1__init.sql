-- ERD(ERDCloud export) 기준 초기 스키마
-- - 시각은 UTC로 DATETIME(6)에 저장한다.
-- - 유튜브 채널·댓글 ID는 데이터 규격 v1의 가명 ID(ch_/cm_ + 64자 hex = 67자)를 그대로 저장한다.

-- 회원 -------------------------------------------------------------------

CREATE TABLE member (
    member_id     BIGINT       NOT NULL AUTO_INCREMENT,
    login_id      VARCHAR(50)  NOT NULL,
    password      VARCHAR(255) NOT NULL COMMENT 'BCrypt 해시값',
    name          VARCHAR(20)  NOT NULL,
    email         VARCHAR(100) NOT NULL COMMENT '승인·반려 안내용',
    organization  VARCHAR(50)  NULL     COMMENT 'ADMIN은 NULL 가능',
    role          VARCHAR(20)  NOT NULL DEFAULT 'INVESTIGATOR' COMMENT 'ADMIN, INVESTIGATOR',
    status        VARCHAR(20)  NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING, ACTIVE, REJECTED, SUSPENDED',
    last_login_at DATETIME(6)  NULL     COMMENT '마지막 로그인 성공 시각(UTC)',
    created_at    DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at    DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (member_id),
    UNIQUE KEY uk_member_login_id (login_id),
    UNIQUE KEY uk_member_email (email)
);

CREATE TABLE member_application (
    application_id  BIGINT       NOT NULL AUTO_INCREMENT,
    investigator_id BIGINT       NOT NULL,
    admin_id        BIGINT       NULL,
    pdf_url         VARCHAR(512) NOT NULL,
    status          VARCHAR(20)  NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING, APPROVED, REJECTED',
    reject_reason   TEXT         NULL     COMMENT 'REJECTED일 때만 입력',
    created_at      DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at      DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    processed_at    DATETIME(6)  NULL     COMMENT '승인·반려한 시각, PENDING이면 NULL',
    PRIMARY KEY (application_id),
    CONSTRAINT fk_member_application_investigator FOREIGN KEY (investigator_id) REFERENCES member (member_id),
    CONSTRAINT fk_member_application_admin FOREIGN KEY (admin_id) REFERENCES member (member_id)
);

-- 제품 -------------------------------------------------------------------

CREATE TABLE category (
    category_id BIGINT      NOT NULL AUTO_INCREMENT,
    name        VARCHAR(50) NOT NULL,
    created_at  DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at  DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (category_id)
);

CREATE TABLE topic (
    topic_id      BIGINT      NOT NULL AUTO_INCREMENT,
    category_id   BIGINT      NOT NULL,
    name          VARCHAR(50) NOT NULL,
    seed_keywords TEXT        NOT NULL,
    created_at    DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at    DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (topic_id),
    CONSTRAINT fk_topic_category FOREIGN KEY (category_id) REFERENCES category (category_id)
);

CREATE TABLE product (
    product_id  BIGINT      NOT NULL AUTO_INCREMENT,
    category_id BIGINT      NOT NULL,
    name        VARCHAR(50) NOT NULL,
    created_at  DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at  DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (product_id),
    CONSTRAINT fk_product_category FOREIGN KEY (category_id) REFERENCES category (category_id)
);

CREATE TABLE product_alias (
    alias_id   BIGINT      NOT NULL AUTO_INCREMENT,
    product_id BIGINT      NOT NULL,
    alias      VARCHAR(50) NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (alias_id),
    CONSTRAINT fk_product_alias_product FOREIGN KEY (product_id) REFERENCES product (product_id)
);

-- 유튜브 수집 데이터 -----------------------------------------------------

CREATE TABLE channel_account (
    channel_id           VARCHAR(67)  NOT NULL COMMENT '가명 채널 ID',
    channel_name         VARCHAR(100) NULL,
    channel_published_at DATETIME(6)  NULL,
    subscriber_count     BIGINT       NULL,
    collected_at         DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (channel_id)
);

CREATE TABLE video (
    video_id            VARCHAR(20)  NOT NULL,
    topic_id            BIGINT       NOT NULL,
    uploader_channel_id VARCHAR(67)  NOT NULL COMMENT '가명 채널 ID',
    title               VARCHAR(255) NOT NULL,
    published_at        DATETIME(6)  NOT NULL,
    comment_count       INT          NULL,
    collected_at        DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (video_id),
    CONSTRAINT fk_video_topic FOREIGN KEY (topic_id) REFERENCES topic (topic_id)
);

CREATE TABLE comment (
    comment_id        VARCHAR(67) NOT NULL COMMENT '가명 댓글 ID',
    video_id          VARCHAR(20) NOT NULL,
    author_channel_id VARCHAR(67) NULL     COMMENT '가명 채널 ID, 작성자 정보가 없으면 NULL',
    parent_comment_id VARCHAR(67) NULL     COMMENT '답글일 때만 입력, FK 없음',
    content           TEXT        NOT NULL,
    like_count        INT         NOT NULL DEFAULT 0,
    published_at      DATETIME(6) NOT NULL,
    collected_at      DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (comment_id),
    KEY idx_comment_video (video_id),
    KEY idx_comment_author (author_channel_id),
    CONSTRAINT fk_comment_video FOREIGN KEY (video_id) REFERENCES video (video_id)
);

-- 분석 결과 --------------------------------------------------------------

CREATE TABLE analysis_run (
    analysis_run_id      BIGINT      NOT NULL AUTO_INCREMENT,
    topic_id             BIGINT      NOT NULL,
    status               VARCHAR(20) NOT NULL DEFAULT 'RUNNING' COMMENT 'RUNNING, DONE, FAILED',
    target_video_count   INT         NULL,
    target_comment_count INT         NULL,
    started_at           DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    finished_at          DATETIME(6) NULL,
    PRIMARY KEY (analysis_run_id),
    CONSTRAINT fk_analysis_run_topic FOREIGN KEY (topic_id) REFERENCES topic (topic_id)
);

CREATE TABLE suspect_cluster (
    cluster_id      BIGINT        NOT NULL AUTO_INCREMENT,
    analysis_run_id BIGINT        NOT NULL,
    product_id      BIGINT        NOT NULL,
    suspicion_score DECIMAL(5, 4) NOT NULL,
    account_count   INT           NOT NULL,
    comment_count   INT           NOT NULL,
    video_count     INT           NOT NULL,
    created_at      DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (cluster_id),
    CONSTRAINT fk_suspect_cluster_analysis_run FOREIGN KEY (analysis_run_id) REFERENCES analysis_run (analysis_run_id),
    CONSTRAINT fk_suspect_cluster_product FOREIGN KEY (product_id) REFERENCES product (product_id)
);

CREATE TABLE cluster_member (
    cluster_member_id BIGINT      NOT NULL AUTO_INCREMENT,
    cluster_id        BIGINT      NOT NULL,
    comment_id        VARCHAR(67) NOT NULL,
    PRIMARY KEY (cluster_member_id),
    UNIQUE KEY uk_cluster_member_cluster_comment (cluster_id, comment_id),
    CONSTRAINT fk_cluster_member_cluster FOREIGN KEY (cluster_id) REFERENCES suspect_cluster (cluster_id),
    CONSTRAINT fk_cluster_member_comment FOREIGN KEY (comment_id) REFERENCES comment (comment_id)
);

CREATE TABLE cluster_signal (
    signal_id    BIGINT         NOT NULL AUTO_INCREMENT,
    cluster_id   BIGINT         NOT NULL,
    signal_type  VARCHAR(30)    NOT NULL COMMENT 'ACCOUNT_FRESHNESS, CROSS_VIDEO, TEXT_SIMILARITY, TIME_SYNC, POPULARITY_BASELINE',
    signal_value DECIMAL(10, 4) NOT NULL,
    contribution DECIMAL(5, 4)  NULL,
    PRIMARY KEY (signal_id),
    CONSTRAINT fk_cluster_signal_cluster FOREIGN KEY (cluster_id) REFERENCES suspect_cluster (cluster_id)
);

CREATE TABLE product_mention (
    mention_id        BIGINT      NOT NULL AUTO_INCREMENT,
    comment_id        VARCHAR(67) NOT NULL,
    product_id        BIGINT      NOT NULL,
    extraction_method VARCHAR(20) NOT NULL COMMENT 'NER, COQE',
    is_primary        BOOLEAN     NOT NULL DEFAULT TRUE COMMENT '선호 개체 여부',
    created_at        DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (mention_id),
    CONSTRAINT fk_product_mention_comment FOREIGN KEY (comment_id) REFERENCES comment (comment_id),
    CONSTRAINT fk_product_mention_product FOREIGN KEY (product_id) REFERENCES product (product_id)
);

-- 검토·조사 --------------------------------------------------------------

CREATE TABLE candidate_review (
    review_id    BIGINT      NOT NULL AUTO_INCREMENT,
    processor_id BIGINT      NULL,
    cluster_id   BIGINT      NOT NULL,
    reason       TEXT        NULL,
    status       VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING, FORWARD, EXCLUDE',
    created_at   DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at   DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    processed_at DATETIME(6) NULL,
    PRIMARY KEY (review_id),
    UNIQUE KEY uk_candidate_review_cluster_id (cluster_id),
    CONSTRAINT fk_candidate_review_processor FOREIGN KEY (processor_id) REFERENCES member (member_id),
    CONSTRAINT fk_candidate_review_cluster FOREIGN KEY (cluster_id) REFERENCES suspect_cluster (cluster_id)
);

CREATE TABLE candidate_investigation (
    investigation_id BIGINT      NOT NULL AUTO_INCREMENT,
    investigator_id  BIGINT      NOT NULL,
    review_id        BIGINT      NOT NULL,
    feedback         TEXT        NULL,
    result           VARCHAR(20) NULL COMMENT 'SUSPECTED, NOT_AD, HOLD',
    created_at       DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at       DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (investigation_id),
    CONSTRAINT fk_candidate_investigation_investigator FOREIGN KEY (investigator_id) REFERENCES member (member_id),
    CONSTRAINT fk_candidate_investigation_review FOREIGN KEY (review_id) REFERENCES candidate_review (review_id)
);
