package com.vidi.domain.member.service

import com.vidi.global.error.BusinessException
import com.vidi.global.error.ErrorCode
import org.apache.pdfbox.Loader
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import org.springframework.web.multipart.MultipartFile
import software.amazon.awssdk.core.sync.RequestBody
import software.amazon.awssdk.services.s3.S3Client
import software.amazon.awssdk.services.s3.model.NoSuchKeyException
import java.io.IOException
import java.util.UUID

@Service
class ApplicationDocuments(
    @Value("\${vidi.signup.bucket:}") private val bucket: String,
    private val s3: S3Client,
) {
    fun upload(file: MultipartFile): String {
        if (file.isEmpty || file.size > MAX_BYTES) throw BusinessException(ErrorCode.PAYLOAD_TOO_LARGE)
        if (file.contentType != "application/pdf") throw BusinessException(ErrorCode.UNSUPPORTED_MEDIA_TYPE)
        val bytes = file.bytes
        validatePdf(bytes)
        val key = "signup-docs/${UUID.randomUUID()}.pdf"
        s3.putObject({ it.bucket(bucket).key(key).contentType("application/pdf") }, RequestBody.fromBytes(bytes))
        return key
    }

    private fun validatePdf(bytes: ByteArray) {
        val usable =
            try {
                Loader.loadPDF(bytes).use { !it.isEncrypted && it.numberOfPages > 0 }
            } catch (e: IOException) {
                throw BusinessException(ErrorCode.INVALID_INPUT, cause = e)
            }
        if (!usable) throw BusinessException(ErrorCode.INVALID_INPUT)
    }

    fun read(key: String): ByteArray {
        requireDocument(key)
        return try {
            s3.getObjectAsBytes { it.bucket(bucket).key(key) }.asByteArray()
        } catch (e: NoSuchKeyException) {
            throw BusinessException(ErrorCode.NOT_FOUND, cause = e)
        }
    }

    fun remove(key: String) {
        requireDocument(key)
        s3.deleteObject { it.bucket(bucket).key(key) }
    }

    private fun requireDocument(key: String) {
        if (!KEY.matches(key)) throw BusinessException(ErrorCode.NOT_FOUND)
    }

    private companion object {
        const val MAX_BYTES = 10L * 1024 * 1024
        val KEY = Regex("signup-docs/[0-9a-f-]{36}\\.pdf")
    }
}
