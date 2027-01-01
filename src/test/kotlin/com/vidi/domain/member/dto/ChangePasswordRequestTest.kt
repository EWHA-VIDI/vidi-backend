package com.vidi.domain.member.dto

import io.kotest.matchers.shouldBe
import jakarta.validation.Validation
import org.junit.jupiter.api.Test

class ChangePasswordRequestTest {
    @Test
    fun `새 비밀번호는 길이와 문자 종류를 함께 검사한다`() {
        Validation.buildDefaultValidatorFactory().use { factory ->
            val validator = factory.validator
            listOf("Abcd1234!", "Abcdef12345").forEach {
                validator.validate(ChangePasswordRequest("old", it)).isEmpty() shouldBe false
            }
            validator.validate(ChangePasswordRequest("old", "Abcdef123!")).isEmpty() shouldBe true
        }
    }
}
