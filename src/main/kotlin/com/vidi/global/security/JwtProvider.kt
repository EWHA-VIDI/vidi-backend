package com.vidi.global.security

import io.jsonwebtoken.ExpiredJwtException
import io.jsonwebtoken.JwtException
import io.jsonwebtoken.Jwts
import io.jsonwebtoken.security.Keys
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.stereotype.Component
import java.time.Clock
import java.util.Date
import java.util.UUID
import javax.crypto.SecretKey

@Component
@EnableConfigurationProperties(JwtProperties::class)
class JwtProvider(
    private val properties: JwtProperties,
    private val clock: Clock,
) {
    private val key: SecretKey =
        properties.secret.toByteArray(Charsets.UTF_8).let { bytes ->
            require(bytes.size >= MIN_SECRET_BYTES) { "JWT 비밀키는 ${MIN_SECRET_BYTES}바이트 이상이어야 합니다." }
            Keys.hmacShaKeyFor(bytes)
        }

    fun createAccessToken(subject: String): String {
        val now = clock.instant()
        return Jwts
            .builder()
            .subject(subject)
            .id(UUID.randomUUID().toString())
            .issuedAt(Date.from(now))
            .expiration(Date.from(now.plus(properties.accessTokenExpiration)))
            .signWith(key)
            .compact()
    }

    fun parse(token: String): JwtParseResult =
        try {
            Jwts
                .parser()
                .verifyWith(key)
                .clock { Date.from(clock.instant()) }
                .build()
                .parseSignedClaims(token)
                .payload
                .subject
                ?.takeIf { it.isNotBlank() }
                ?.let { JwtParseResult.Valid(it) }
                ?: JwtParseResult.Invalid
        } catch (_: ExpiredJwtException) {
            JwtParseResult.Expired
        } catch (_: JwtException) {
            JwtParseResult.Invalid
        } catch (_: IllegalArgumentException) {
            JwtParseResult.Invalid
        }

    private companion object {
        const val MIN_SECRET_BYTES = 32
    }
}
