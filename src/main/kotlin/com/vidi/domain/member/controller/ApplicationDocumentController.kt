package com.vidi.domain.member.controller

import com.vidi.domain.member.controller.docs.ApplicationDocumentControllerDocs
import com.vidi.domain.member.service.ApplicationDocumentQueryService
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.CacheControl
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RestController

@Tag(name = "가입 심사")
@RestController
class ApplicationDocumentController(
    private val documents: ApplicationDocumentQueryService,
) : ApplicationDocumentControllerDocs {
    @GetMapping("/api/admin/applications/{applicationId}/document", produces = [MediaType.APPLICATION_PDF_VALUE])
    override fun document(
        @PathVariable applicationId: Long,
    ): ResponseEntity<ByteArray> =
        ResponseEntity
            .ok()
            .cacheControl(CacheControl.noStore())
            .header(HttpHeaders.CONTENT_DISPOSITION, "inline")
            .contentType(MediaType.APPLICATION_PDF)
            .body(documents.read(applicationId))
}
