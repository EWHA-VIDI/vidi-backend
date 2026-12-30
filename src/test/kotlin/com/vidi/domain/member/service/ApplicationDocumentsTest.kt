package com.vidi.domain.member.service

import com.vidi.global.error.BusinessException
import com.vidi.global.error.ErrorCode
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.mockk.mockk
import org.junit.jupiter.api.Test
import org.springframework.mock.web.MockMultipartFile

class ApplicationDocumentsTest {
    private val documents = ApplicationDocuments("test", mockk())

    @Test
    fun `확장자와 MIME만 PDF인 서류는 저장 전에 거부한다`() {
        val input = MockMultipartFile("document", "proof.pdf", "application/pdf", "example".toByteArray())
        shouldThrow<BusinessException> { documents.upload(input) }.errorCode shouldBe ErrorCode.INVALID_INPUT
    }

    @Test
    fun `외부 주소를 저장소 키로 사용할 수 없다`() {
        val error = shouldThrow<BusinessException> { documents.read("https://example.org/proof.pdf") }
        error.errorCode shouldBe ErrorCode.NOT_FOUND
    }
}
