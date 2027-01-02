package com.vidi.global.validation

import jakarta.validation.ConstraintValidator
import jakarta.validation.ConstraintValidatorContext

class BcryptPasswordValidator : ConstraintValidator<BcryptPassword, String> {
    override fun isValid(
        value: String?,
        context: ConstraintValidatorContext,
    ): Boolean = value == null || value.toByteArray(Charsets.UTF_8).size <= MAX_BYTES

    private companion object {
        const val MAX_BYTES = 72
    }
}
