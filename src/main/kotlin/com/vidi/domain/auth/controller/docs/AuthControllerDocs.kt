package com.vidi.domain.auth.controller.docs

import com.vidi.domain.auth.dto.AuthSessionResponse
import com.vidi.domain.auth.dto.LoginRequest
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.enums.ParameterIn
import io.swagger.v3.oas.annotations.media.Schema
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse

private const val SESSION_COOKIE = "브라우저가 로그인 후 자동으로 전송하는 HttpOnly 세션 쿠키"
private const val CSRF_HEADER = "로그인 시 받은 XSRF-TOKEN 쿠키 값을 입력합니다. 세션이 있으면 필수입니다."

interface AuthControllerDocs {
    @Operation(
        summary = "이메일 로그인",
        description = """
## 요청
이메일과 비밀번호를 JSON으로 보냅니다. 기존 토큰은 필요하지 않습니다.
이메일은 최대 100자, 비밀번호는 최대 72자이며 두 값 모두 공백만 입력할 수 없습니다.

## 성공 시
기존 세션을 폐기하고 VIDI_SESSION과 XSRF-TOKEN 쿠키를 발급합니다.
이후 보호 API에는 같은 세션 쿠키와 Authorization 헤더(Bearer 방식)가 모두 필요합니다.

| status | 화면 |
| --- | --- |
| ACTIVE | ADMIN은 탐지 후보, INVESTIGATOR는 조사 후보 |
| PENDING | 승인 대기 |
| REJECTED | 반려 안내 |
| SUSPENDED | 정지 안내 |

## 오류
- 400 INVALID_INPUT — 형식 또는 필수 값 오류입니다. errors 배열에서 필드별 사유를 확인합니다.
- 401 UNAUTHORIZED — 이메일 또는 비밀번호를 확인하세요. 기존 세션은 유지됩니다.
- 415 UNSUPPORTED_MEDIA_TYPE — Content-Type을 application/json으로 설정하세요.
- 429 LOGIN_RATE_LIMITED — 이메일별 5분에 최대 5회 시도할 수 있습니다. 성공하면 횟수를 초기화합니다.
""",
    )
    fun login(
        input: LoginRequest,
        request: HttpServletRequest,
        response: HttpServletResponse,
    ): AuthSessionResponse

    @Operation(
        summary = "인증 세션 갱신",
        description = """
## 요청
요청 본문과 Bearer 토큰은 필요하지 않습니다. 로그인한 브라우저에서 세션 쿠키를 유지하고
XSRF-TOKEN 쿠키 값을 X-XSRF-TOKEN 헤더에 담아 보냅니다.

## 성공 시
세션 ID를 교체하고 새 accessToken과 현재 회원의 role, status를 반환합니다.
정지된 회원도 상태 안내를 확인할 수 있으며 증거 접근은 허용되지 않습니다.

## 오류
- 401 UNAUTHORIZED — 세션이 만료·폐기되었거나 회원이 없습니다. 갱신을 반복하지 않습니다.
- 403 FORBIDDEN — 세션의 CSRF 값과 요청 헤더가 일치하지 않거나 헤더가 없습니다.
""",
        parameters = [
            Parameter(
                name = "VIDI_SESSION",
                `in` = ParameterIn.COOKIE,
                required = true,
                description = SESSION_COOKIE,
                schema = Schema(type = "string"),
            ),
            Parameter(
                name = "X-XSRF-TOKEN",
                `in` = ParameterIn.HEADER,
                required = true,
                description = CSRF_HEADER,
                schema = Schema(type = "string"),
            ),
        ],
    )
    fun refresh(request: HttpServletRequest): AuthSessionResponse

    @Operation(
        summary = "로그아웃",
        description = """
## 요청
본문은 없습니다. 로그인 세션이 있으면 XSRF-TOKEN 쿠키 값을 X-XSRF-TOKEN 헤더에 담아 보냅니다.

다른 탭에서 바뀐 세션을 보호하려면 화면에서 사용 중인 accessToken의 sub를 X-VIDI-Login에 보냅니다.

## 성공 시
현재 세션과 두 쿠키를 폐기합니다. 해당 로그인에서 발급한 모든 accessToken은 즉시 사용할 수 없습니다.
헤더가 현재 세션과 다르면 세션과 쿠키를 유지하고 204를 반환합니다.
이미 세션이 없는 경우에도 204를 반환합니다. 응답 본문은 없습니다.

## 오류
- 403 FORBIDDEN — 세션이 있는데 CSRF 헤더가 없거나 일치하지 않습니다. 세션은 유지됩니다.
""",
        parameters = [
            Parameter(
                name = "X-VIDI-Login",
                `in` = ParameterIn.HEADER,
                description = "로그아웃을 요청한 탭의 로그인 식별자(accessToken의 sub)",
                schema = Schema(type = "string"),
            ),
            Parameter(
                name = "VIDI_SESSION",
                `in` = ParameterIn.COOKIE,
                description = SESSION_COOKIE,
                schema = Schema(type = "string"),
            ),
            Parameter(
                name = "X-XSRF-TOKEN",
                `in` = ParameterIn.HEADER,
                description = CSRF_HEADER,
                schema = Schema(type = "string"),
            ),
        ],
    )
    fun logout(
        request: HttpServletRequest,
        response: HttpServletResponse,
    )
}
