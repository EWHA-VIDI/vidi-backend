package com.vidi.domain.member.dto

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

data class UpdateAccountRequest(
    @field:NotBlank @field:Size(max = 20) val name: String,
)
