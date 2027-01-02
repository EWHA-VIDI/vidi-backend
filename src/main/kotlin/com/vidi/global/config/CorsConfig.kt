package com.vidi.global.config

import com.vidi.global.logging.TraceIdFilter
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpHeaders
import org.springframework.web.cors.CorsConfiguration
import org.springframework.web.cors.CorsConfigurationSource
import org.springframework.web.cors.UrlBasedCorsConfigurationSource
import java.time.Duration

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(CorsProperties::class)
class CorsConfig {
    @Bean
    fun corsConfigurationSource(properties: CorsProperties): CorsConfigurationSource {
        val configuration =
            CorsConfiguration().apply {
                allowedOrigins = properties.allowedOrigins
                allowedMethods = listOf("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
                allowedHeaders =
                    listOf(
                        HttpHeaders.AUTHORIZATION,
                        HttpHeaders.CONTENT_TYPE,
                        HttpHeaders.ACCEPT,
                        "X-XSRF-TOKEN",
                        "X-VIDI-Login",
                        TraceIdFilter.TRACE_ID_HEADER,
                    )
                exposedHeaders = listOf(TraceIdFilter.TRACE_ID_HEADER)
                allowCredentials = true
                setMaxAge(Duration.ofHours(1))
            }
        return UrlBasedCorsConfigurationSource().apply {
            registerCorsConfiguration("/**", configuration)
        }
    }
}
