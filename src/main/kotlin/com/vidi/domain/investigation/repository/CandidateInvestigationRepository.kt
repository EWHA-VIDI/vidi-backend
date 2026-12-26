package com.vidi.domain.investigation.repository

import com.vidi.domain.investigation.entity.CandidateInvestigation
import org.springframework.data.jpa.repository.JpaRepository

interface CandidateInvestigationRepository : JpaRepository<CandidateInvestigation, Long>
