package com.vidi.global.error

import com.vidi.global.response.ErrorResponse
import com.vidi.global.response.ErrorResponse.FieldError
import jakarta.servlet.http.HttpServletRequest
import jakarta.validation.ConstraintViolationException
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.security.access.AccessDeniedException
import org.springframework.security.core.AuthenticationException
import org.springframework.validation.BindException
import org.springframework.validation.Errors
import org.springframework.validation.method.ParameterErrors
import org.springframework.web.HttpMediaTypeNotSupportedException
import org.springframework.web.HttpRequestMethodNotSupportedException
import org.springframework.web.bind.MissingServletRequestParameterException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.method.annotation.HandlerMethodValidationException
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException
import org.springframework.web.servlet.NoHandlerFoundException
import org.springframework.web.servlet.resource.NoResourceFoundException
import org.springframework.web.ErrorResponse as SpringErrorResponse

private const val INVALID_VALUE_REASON = "올바르지 않은 값입니다."
private const val TYPE_MISMATCH_REASON = "형식이 올바르지 않습니다."
private const val MISSING_VALUE_REASON = "필수 값입니다."

@RestControllerAdvice
class GlobalExceptionHandler {
    private val log = LoggerFactory.getLogger(javaClass)

    @ExceptionHandler(BusinessException::class)
    fun handleBusiness(e: BusinessException): ResponseEntity<ErrorResponse> {
        if (e.errorCode.status.is5xxServerError) {
            log.error("BusinessException: code={}, message={}", e.errorCode.name, e.message, e)
        } else {
            log.warn("BusinessException: code={}, message={}", e.errorCode.name, e.message, e)
        }
        return respond(e.errorCode, e.errors)
    }

    // MethodArgumentNotValidException(@RequestBody, @ModelAttribute)도 BindException이다.
    @ExceptionHandler(BindException::class)
    fun handleBind(e: BindException): ResponseEntity<ErrorResponse> {
        val errors = e.bindingResult.toFieldErrors()
        return respond(ErrorCode.INVALID_INPUT, errors)
    }

    @ExceptionHandler(HandlerMethodValidationException::class)
    fun handleHandlerMethodValidation(
        e: HandlerMethodValidationException,
        request: HttpServletRequest,
    ): ResponseEntity<ErrorResponse> {
        if (e.isForReturnValue) {
            log.error("Return value validation failed: {} {}", request.method, request.requestURI, e)
            return respond(ErrorCode.INTERNAL_ERROR)
        }
        val errors =
            e.parameterValidationResults.flatMap { result ->
                if (result is ParameterErrors) {
                    result.toFieldErrors()
                } else {
                    val field = result.methodParameter.parameterName.orEmpty()
                    result.resolvableErrors.map { error ->
                        FieldError(field, error.defaultMessage ?: INVALID_VALUE_REASON)
                    }
                }
            }
        return respond(ErrorCode.INVALID_INPUT, errors)
    }

    // 서비스·엔티티 검증 실패는 서버 버그일 수 있어 로그를 남긴다.
    @ExceptionHandler(ConstraintViolationException::class)
    fun handleConstraintViolation(
        e: ConstraintViolationException,
        request: HttpServletRequest,
    ): ResponseEntity<ErrorResponse> {
        log.warn("ConstraintViolationException: {} {}, message={}", request.method, request.requestURI, e.message)
        val errors =
            e.constraintViolations.map { violation ->
                FieldError(
                    violation.propertyPath
                        .lastOrNull()
                        ?.name
                        .orEmpty(),
                    violation.message,
                )
            }
        return respond(ErrorCode.INVALID_INPUT, errors)
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException::class)
    fun handleTypeMismatch(e: MethodArgumentTypeMismatchException): ResponseEntity<ErrorResponse> =
        respond(ErrorCode.INVALID_INPUT, listOf(FieldError(e.name, TYPE_MISMATCH_REASON)))

    @ExceptionHandler(MissingServletRequestParameterException::class)
    fun handleMissingParameter(e: MissingServletRequestParameterException): ResponseEntity<ErrorResponse> =
        respond(ErrorCode.INVALID_INPUT, listOf(FieldError(e.parameterName, MISSING_VALUE_REASON)))

    @ExceptionHandler(HttpMessageNotReadableException::class, HttpMediaTypeNotSupportedException::class)
    fun handleUnreadableBody(): ResponseEntity<ErrorResponse> = respond(ErrorCode.INVALID_INPUT)

    @ExceptionHandler(NoResourceFoundException::class, NoHandlerFoundException::class)
    fun handleNotFound(): ResponseEntity<ErrorResponse> = respond(ErrorCode.NOT_FOUND)

    @ExceptionHandler(HttpRequestMethodNotSupportedException::class)
    fun handleMethodNotSupported(): ResponseEntity<ErrorResponse> = respond(ErrorCode.METHOD_NOT_ALLOWED)

    @ExceptionHandler(Exception::class)
    fun handleUnexpected(
        e: Exception,
        request: HttpServletRequest,
    ): ResponseEntity<ErrorResponse> {
        // Spring Security의 EntryPoint와 AccessDeniedHandler가 401·403 응답을 만들도록 넘긴다.
        if (e is AccessDeniedException || e is AuthenticationException) throw e
        if (e is SpringErrorResponse && e.statusCode.is4xxClientError) {
            log.warn(
                "Spring client error: {} {}, status={}, exception={}",
                request.method,
                request.requestURI,
                e.statusCode,
                e.javaClass.name,
            )
            return respond(clientErrorCode(e.statusCode.value()))
        }
        log.error("Unhandled exception: {} {}", request.method, request.requestURI, e)
        return respond(ErrorCode.INTERNAL_ERROR)
    }
}

// 대응하는 ErrorCode가 없는 4xx는 INVALID_INPUT으로 응답한다.
private fun clientErrorCode(status: Int): ErrorCode =
    when (status) {
        HttpStatus.UNAUTHORIZED.value() -> ErrorCode.UNAUTHORIZED
        HttpStatus.FORBIDDEN.value() -> ErrorCode.FORBIDDEN
        HttpStatus.NOT_FOUND.value() -> ErrorCode.NOT_FOUND
        HttpStatus.METHOD_NOT_ALLOWED.value() -> ErrorCode.METHOD_NOT_ALLOWED
        else -> ErrorCode.INVALID_INPUT
    }

// 바인딩 실패 메시지에는 타입 변환 예외 같은 내부 정보가 들어 있어 고정 문구로 바꾼다.
// 클래스 단위 오류의 objectName은 DTO 변수명이라 field를 비워 둔다.
private fun Errors.toFieldErrors(): List<FieldError> =
    fieldErrors.map { error ->
        val reason = if (error.isBindingFailure) TYPE_MISMATCH_REASON else error.defaultMessage ?: INVALID_VALUE_REASON
        FieldError(error.field, reason)
    } + globalErrors.map { error -> FieldError("", error.defaultMessage ?: INVALID_VALUE_REASON) }

private fun respond(
    errorCode: ErrorCode,
    errors: List<FieldError> = emptyList(),
): ResponseEntity<ErrorResponse> = ResponseEntity.status(errorCode.status).body(ErrorResponse.of(errorCode, errors))
