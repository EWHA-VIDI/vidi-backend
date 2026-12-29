-- 조사 결과의 판단 근거를 추가하고, 조사관마다 후보당 결과를 한 건만 두도록 막는다.

ALTER TABLE candidate_investigation
    ADD COLUMN reason TEXT NULL AFTER result,
    ADD CONSTRAINT uk_candidate_investigation_investigator_review UNIQUE (investigator_id, review_id);
