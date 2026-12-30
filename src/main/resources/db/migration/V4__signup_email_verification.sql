ALTER TABLE member MODIFY login_id VARCHAR(100) NOT NULL;
ALTER TABLE member_application ADD COLUMN document_name VARCHAR(255) NULL;
CREATE TABLE signup_email_verification (
    email VARCHAR(100) NOT NULL PRIMARY KEY,
    code_hash VARCHAR(100) NOT NULL,
    sent_at DATETIME(6) NOT NULL,
    expires_at DATETIME(6) NOT NULL,
    attempts INT NOT NULL DEFAULT 0,
    token_hash CHAR(64) NULL,
    INDEX idx_signup_verification_expiry (expires_at)
);
