package com.vidi.domain.member.controller.docs

import io.swagger.v3.oas.annotations.Operation
import org.springframework.http.ResponseEntity

interface ApplicationDocumentControllerDocs {
    @Operation(summary = "가입 심사 서류 열람", description = "활성 관리자만 신청에 연결된 PDF를 열 수 있습니다.")
    fun document(applicationId: Long): ResponseEntity<ByteArray>
}
