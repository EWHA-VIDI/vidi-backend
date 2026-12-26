package com.vidi.domain.review.repository

import com.vidi.domain.review.entity.CandidateReview
import org.springframework.data.jpa.repository.JpaRepository

interface CandidateReviewRepository : JpaRepository<CandidateReview, Long>
